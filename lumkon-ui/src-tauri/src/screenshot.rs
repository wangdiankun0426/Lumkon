// 截图工具：虚拟桌面捕获、冻结覆盖层、剪贴板写图、贴图窗口与全局快捷键
// 截屏与剪贴板均走 Windows 原生 API，保证与 Tauri 窗口坐标同为物理像素

use std::collections::HashMap;
use std::ffi::c_void;
use std::sync::atomic::{AtomicBool, AtomicU32, Ordering};
use std::sync::Mutex;
use std::time::Duration;

use base64::engine::general_purpose::STANDARD;
use base64::Engine as _;
use tauri::ipc::Response;
use tauri::{
    AppHandle, Emitter, Manager, PhysicalPosition, PhysicalSize, State, WebviewUrl, WebviewWindow,
    WebviewWindowBuilder,
};
use tauri_plugin_global_shortcut::{Code, Modifiers, Shortcut};
use webview2_com::Microsoft::Web::WebView2::Win32::ICoreWebView2Settings3;
use windows_core::Interface;
use windows::Win32::Foundation::{GlobalFree, HANDLE, HGLOBAL};
use windows::Win32::Graphics::Gdi::{
    BitBlt, CreateCompatibleBitmap, CreateCompatibleDC, DeleteDC, DeleteObject, GetDC, GetDIBits,
    ReleaseDC, SelectObject, BITMAPINFO, BITMAPINFOHEADER, BITMAPV5HEADER, BI_BITFIELDS, BI_RGB,
    CAPTUREBLT, DIB_RGB_COLORS, SRCCOPY,
};
use windows::Win32::System::DataExchange::{
    CloseClipboard, EmptyClipboard, OpenClipboard, RegisterClipboardFormatW, SetClipboardData,
};
use windows::Win32::System::Memory::{GlobalAlloc, GlobalLock, GlobalUnlock, GMEM_MOVEABLE};
use windows::Win32::System::Ole::CF_DIBV5;
use windows::Win32::UI::WindowsAndMessaging::{
    GetSystemMetrics, SM_CXVIRTUALSCREEN, SM_CYVIRTUALSCREEN, SM_XVIRTUALSCREEN, SM_YVIRTUALSCREEN,
};

/// 覆盖层窗口标签，启动时预创建并常驻隐藏
pub const OVERLAY_LABEL: &str = "screenshot-overlay";
/// 截图就绪事件，覆盖层页面监听后主动拉取像素
pub const CAPTURED_EVENT: &str = "screenshot-captured";
/// 贴图窗口标签前缀
const PIN_PREFIX: &str = "pin-";
/// 页面就绪后等待显示的最长时间，超时释放忙碌标记，避免永久卡死
const SHOW_WATCHDOG: Duration = Duration::from_secs(3);

static CAPTURE_SEQ: AtomicU32 = AtomicU32::new(0);
static PIN_SEQ: AtomicU32 = AtomicU32::new(0);

/// 虚拟桌面截图，rgba 为按图像坐标排列的像素数据
struct CaptureImage {
    seq: u32,
    origin_x: i32,
    origin_y: i32,
    width: u32,
    height: u32,
    rgba: Vec<u8>,
}

/// 截图与贴图共享状态
pub struct CaptureState {
    image: Mutex<Option<CaptureImage>>,
    pending: Mutex<Option<CapturedPayload>>,
    busy: AtomicBool,
    pins: Mutex<HashMap<String, Vec<u8>>>,
}

impl Default for CaptureState {
    fn default() -> Self {
        Self {
            image: Mutex::new(None),
            pending: Mutex::new(None),
            busy: AtomicBool::new(false),
            pins: Mutex::new(HashMap::new()),
        }
    }
}

/// 发给覆盖层页面的截图几何信息
#[derive(Clone, serde::Serialize)]
#[serde(rename_all = "camelCase")]
pub struct CapturedPayload {
    seq: u32,
    width: u32,
    height: u32,
    origin_x: i32,
    origin_y: i32,
}

/// 截图快捷键 Ctrl+Q
pub fn capture_shortcut() -> Shortcut {
    Shortcut::new(Some(Modifiers::CONTROL), Code::KeyQ)
}

/// 窗口加载地址，与主窗口共用 hash 路由入口
fn window_url(route: &str) -> WebviewUrl {
    if tauri::is_dev() {
        WebviewUrl::App(format!("index.html{}", route).into())
    } else {
        WebviewUrl::External(crate::app_webview_url(route))
    }
}

/// 关闭 WebView2 浏览器加速键，否则 Ctrl+T / Ctrl+W 会被 WebView2 吞掉
fn disable_browser_accelerator_keys(window: &WebviewWindow) {
    let _ = window.with_webview(|webview| {
        let controller = webview.controller();
        let Ok(core) = (unsafe { controller.CoreWebView2() }) else {
            return;
        };
        let Ok(settings) = (unsafe { core.Settings() }) else {
            return;
        };
        let Ok(settings3) = settings.cast::<ICoreWebView2Settings3>() else {
            return;
        };
        let _ = unsafe { settings3.SetAreBrowserAcceleratorKeysEnabled(false) };
    });
}

/// 预创建覆盖层窗口，启动阶段不可见，触发时只更新几何并显示
pub fn ensure_overlay(app: &AppHandle) -> Result<WebviewWindow, String> {
    if let Some(window) = app.get_webview_window(OVERLAY_LABEL) {
        return Ok(window);
    }
    let window = WebviewWindowBuilder::new(app, OVERLAY_LABEL, window_url("#/tools/screenshot"))
        .title("Lumkon 截图")
        .decorations(false)
        .always_on_top(true)
        .skip_taskbar(true)
        .resizable(false)
        .shadow(false)
        .visible(false)
        .focused(false)
        .background_throttling(tauri::utils::config::BackgroundThrottlingPolicy::Disabled)
        .build()
        .map_err(|e| format!("创建截图覆盖层失败: {}", e))?;
    disable_browser_accelerator_keys(&window);
    Ok(window)
}

/// 触发一次截图，快捷键与顶栏工具入口共用
pub fn start_capture(app: &AppHandle) {
    let Some(state) = app.try_state::<CaptureState>() else {
        return;
    };
    // 覆盖层已经显示时不重复截图，避免把覆盖层自身截入画面
    if let Some(window) = app.get_webview_window(OVERLAY_LABEL) {
        if window.is_visible().unwrap_or(false) {
            return;
        }
    }
    // 连续触发时只保留第一次，避免覆盖层叠加
    if state.busy.swap(true, Ordering::SeqCst) {
        return;
    }
    let app_handle = app.clone();
    tauri::async_runtime::spawn_blocking(move || {
        // 截图前确保覆盖层不可见，防止窗口边界或阴影进入画面
        if let Some(window) = app_handle.get_webview_window(OVERLAY_LABEL) {
            let _ = window.hide();
        }
        let image = match capture_virtual_screen() {
            Ok(image) => image,
            Err(error) => {
                reset_busy(&app_handle);
                report_error(&app_handle, &error);
                return;
            }
        };
        let window = match ensure_overlay(&app_handle) {
            Ok(window) => window,
            Err(error) => {
                reset_busy(&app_handle);
                report_error(&app_handle, &error);
                return;
            }
        };
        let seq = CAPTURE_SEQ.fetch_add(1, Ordering::Relaxed) + 1;
        let payload = CapturedPayload {
            seq,
            width: image.width,
            height: image.height,
            origin_x: image.origin_x,
            origin_y: image.origin_y,
        };
        {
            let state = app_handle.state::<CaptureState>();
            let mut slot = state.image.lock().expect("capture image mutex poisoned");
            *slot = Some(CaptureImage { seq, ..image });
            let mut pending = state.pending.lock().expect("capture pending mutex poisoned");
            *pending = Some(payload.clone());
        }
        // 窗口位置与尺寸统一用物理像素，避免高 DPI 下与截图错位
        let _ = window.set_position(PhysicalPosition::new(payload.origin_x, payload.origin_y));
        let _ = window.set_size(PhysicalSize::new(payload.width, payload.height));
        let _ = app_handle.emit_to(OVERLAY_LABEL, CAPTURED_EVENT, payload);
        schedule_show_watchdog(app_handle, seq);
    });
}

/// 页面未在限定时间内完成显示时释放忙碌标记
fn schedule_show_watchdog(app: AppHandle, seq: u32) {
    std::thread::spawn(move || {
        std::thread::sleep(SHOW_WATCHDOG);
        let state = app.state::<CaptureState>();
        if !state.busy.load(Ordering::SeqCst) {
            return;
        }
        let pending_seq = state
            .pending
            .lock()
            .expect("capture pending mutex poisoned")
            .as_ref()
            .map(|payload| payload.seq);
        if pending_seq != Some(seq) {
            return;
        }
        state.pending.lock().expect("capture pending mutex poisoned").take();
        state.image.lock().expect("capture image mutex poisoned").take();
        reset_busy(&app);
        if let Some(window) = app.get_webview_window(OVERLAY_LABEL) {
            let _ = window.hide();
        }
    });
}

/// 重置忙碌标记
fn reset_busy(app: &AppHandle) {
    if let Some(state) = app.try_state::<CaptureState>() {
        state.busy.store(false, Ordering::SeqCst);
    }
}

/// 隐藏覆盖层并释放截图数据
fn reset_overlay(app: &AppHandle) {
    if let Some(state) = app.try_state::<CaptureState>() {
        state.image.lock().expect("capture image mutex poisoned").take();
        state.pending.lock().expect("capture pending mutex poisoned").take();
        state.busy.store(false, Ordering::SeqCst);
    }
    if let Some(window) = app.get_webview_window(OVERLAY_LABEL) {
        let _ = window.hide();
    }
}

/// 在托盘提示中展示可读错误
pub fn report_error(app: &AppHandle, message: &str) {
    eprintln!("screenshot error: {}", message);
    if let Some(tray) = app.tray_by_id("main-tray") {
        let _ = tray.set_tooltip(Some(format!("截图功能异常：{}", message)));
    }
}

/// 快捷键注册失败时提示用户，功能仍可由顶栏工具入口触发
pub fn report_shortcut_error(app: &AppHandle, message: &str) {
    eprintln!("global shortcut registration failed: {}", message);
    if let Some(tray) = app.tray_by_id("main-tray") {
        let _ = tray.set_tooltip(Some("截图快捷键 Ctrl+Q 注册失败，可能被其他应用占用"));
    }
}

/// 窗口事件入口，负责清理贴图引用与覆盖层状态
pub fn on_window_event(app: &AppHandle, label: &str, event: &tauri::WindowEvent) {
    match event {
        tauri::WindowEvent::Destroyed => {
            if label == OVERLAY_LABEL {
                reset_overlay(app);
            } else if label.starts_with(PIN_PREFIX) {
                if let Some(state) = app.try_state::<CaptureState>() {
                    state.pins.lock().expect("pin map mutex poisoned").remove(label);
                }
            }
        }
        tauri::WindowEvent::CloseRequested { api, .. } if label == OVERLAY_LABEL => {
            api.prevent_close();
            reset_overlay(app);
        }
        _ => {}
    }
}

/// 快捷键与工具入口共用的说明：截图成功后由页面拉取像素并回调显示
#[tauri::command]
pub fn screenshot_start(app: AppHandle) {
    start_capture(&app);
}

/// 覆盖层页面监听就绪后调用，补发错过的截图事件
#[tauri::command]
pub fn screenshot_overlay_ready(app: AppHandle) {
    let Some(state) = app.try_state::<CaptureState>() else {
        return;
    };
    let payload = state
        .pending
        .lock()
        .expect("capture pending mutex poisoned")
        .clone();
    if let Some(payload) = payload {
        let _ = app.emit_to(OVERLAY_LABEL, CAPTURED_EVENT, payload);
    }
}

/// 页面取走截图原始像素，一次性交付后释放内存
#[tauri::command]
pub fn screenshot_fetch(state: State<'_, CaptureState>, seq: u32) -> Result<Response, String> {
    let mut slot = state.image.lock().map_err(|_| "截图状态异常".to_string())?;
    let image = slot.take().ok_or_else(|| "截图数据不存在".to_string())?;
    if image.seq != seq {
        return Err("截图数据已过期".to_string());
    }
    Ok(Response::new(image.rgba))
}

/// 页面完成绘制后显示覆盖层并解除忙碌标记
#[tauri::command]
pub fn screenshot_show(app: AppHandle) {
    if let Some(window) = app.get_webview_window(OVERLAY_LABEL) {
        // 页面加载完成后再设置一次，避免首次创建时 WebView2 尚未初始化导致加速键未关闭
        disable_browser_accelerator_keys(&window);
        let _ = window.show();
        let _ = window.set_focus();
    }
    if let Some(state) = app.try_state::<CaptureState>() {
        state.pending.lock().expect("capture pending mutex poisoned").take();
        state.busy.store(false, Ordering::SeqCst);
    }
}

/// 取消截图
#[tauri::command]
pub fn screenshot_cancel(app: AppHandle) {
    reset_overlay(&app);
}

/// 将合成后的选区 PNG 写入剪贴板
#[tauri::command]
pub async fn screenshot_copy(app: AppHandle, png_base64: String) -> Result<(), String> {
    let bytes = STANDARD
        .decode(png_base64.as_bytes())
        .map_err(|e| format!("截图数据解析失败: {}", e))?;
    tauri::async_runtime::spawn_blocking(move || write_png_to_clipboard(&bytes))
        .await
        .map_err(|e| format!("写入剪贴板任务失败: {}", e))??;
    reset_overlay(&app);
    Ok(())
}

/// 创建置顶贴图窗口，位置与尺寸均为物理像素
#[tauri::command]
pub async fn screenshot_pin(
    app: AppHandle,
    png_base64: String,
    x: i32,
    y: i32,
    width: u32,
    height: u32,
) -> Result<(), String> {
    let bytes = STANDARD
        .decode(png_base64.as_bytes())
        .map_err(|e| format!("贴图数据解析失败: {}", e))?;
    if bytes.is_empty() {
        return Err("贴图数据为空".to_string());
    }
    let label = format!("{}{}", PIN_PREFIX, PIN_SEQ.fetch_add(1, Ordering::Relaxed) + 1);
    let window = WebviewWindowBuilder::new(&app, &label, window_url("#/tools/pin"))
        .title("Lumkon 贴图")
        .decorations(false)
        .transparent(true)
        .always_on_top(true)
        .skip_taskbar(true)
        .shadow(false)
        .resizable(false)
        .maximizable(false)
        .no_redirection_bitmap(true)
        .visible(false)
        .build()
        .map_err(|e| format!("创建贴图窗口失败: {}", e))?;
    let _ = window.set_position(PhysicalPosition::new(x, y));
    let _ = window.set_size(PhysicalSize::new(width.max(1), height.max(1)));
    disable_browser_accelerator_keys(&window);
    {
        let state = app.state::<CaptureState>();
        let mut pins = state.pins.lock().map_err(|_| "贴图状态异常".to_string())?;
        pins.insert(label, bytes);
    }
    window.show().map_err(|e| format!("显示贴图失败: {}", e))?;
    let _ = window.set_focus();
    reset_overlay(&app);
    Ok(())
}

/// 贴图页面取图，取走后从内存移除，避免重复占用
#[tauri::command]
pub fn pin_fetch(
    app: AppHandle,
    state: State<'_, CaptureState>,
    label: String,
) -> Result<String, String> {
    // 页面加载完成后补一次加速键禁用，保证 Ctrl+W 能被页面接收
    if let Some(window) = app.get_webview_window(&label) {
        disable_browser_accelerator_keys(&window);
    }
    let mut pins = state.pins.lock().map_err(|_| "贴图状态异常".to_string())?;
    let bytes = pins.remove(&label).ok_or_else(|| "贴图数据不存在".to_string())?;
    Ok(STANDARD.encode(bytes))
}

/// 调整贴图窗口尺寸
#[tauri::command]
pub fn pin_resize(app: AppHandle, label: String, width: u32, height: u32) {
    if let Some(window) = app.get_webview_window(&label) {
        let _ = window.set_size(PhysicalSize::new(width.max(1), height.max(1)));
    }
}

/// 关闭贴图窗口，引用由 Destroyed 事件清理
#[tauri::command]
pub fn pin_close(app: AppHandle, label: String) {
    if let Some(window) = app.get_webview_window(&label) {
        let _ = window.close();
    }
}

/// 捕获整个虚拟桌面，返回按图像坐标排列的 RGBA 像素
fn capture_virtual_screen() -> Result<CaptureImage, String> {
    unsafe {
        let origin_x = GetSystemMetrics(SM_XVIRTUALSCREEN);
        let origin_y = GetSystemMetrics(SM_YVIRTUALSCREEN);
        let width = GetSystemMetrics(SM_CXVIRTUALSCREEN);
        let height = GetSystemMetrics(SM_CYVIRTUALSCREEN);
        if width <= 0 || height <= 0 {
            return Err("无法获取屏幕尺寸".to_string());
        }
        let width = width as u32;
        let height = height as u32;
        let screen_dc = GetDC(None);
        if screen_dc.is_invalid() {
            return Err("无法获取屏幕设备上下文".to_string());
        }
        let memory_dc = CreateCompatibleDC(Some(screen_dc));
        if memory_dc.is_invalid() {
            ReleaseDC(None, screen_dc);
            return Err("无法创建截图设备上下文".to_string());
        }
        let bitmap = CreateCompatibleBitmap(screen_dc, width as i32, height as i32);
        if bitmap.is_invalid() {
            let _ = DeleteDC(memory_dc);
            ReleaseDC(None, screen_dc);
            return Err("无法创建截图位图".to_string());
        }
        let previous = SelectObject(memory_dc, bitmap.into());
        let blt = BitBlt(
            memory_dc,
            0,
            0,
            width as i32,
            height as i32,
            Some(screen_dc),
            origin_x,
            origin_y,
            SRCCOPY | CAPTUREBLT,
        );
        // GetDIBits 要求位图未选入设备上下文，读取像素前先恢复
        SelectObject(memory_dc, previous);
        if let Err(error) = blt {
            let _ = DeleteObject(bitmap.into());
            let _ = DeleteDC(memory_dc);
            ReleaseDC(None, screen_dc);
            return Err(format!("截取屏幕失败: {}", error));
        }
        let mut info = BITMAPINFO::default();
        info.bmiHeader.biSize = std::mem::size_of::<BITMAPINFOHEADER>() as u32;
        info.bmiHeader.biWidth = width as i32;
        // 负高度表示自上而下存储，省去后续整图翻转
        info.bmiHeader.biHeight = -(height as i32);
        info.bmiHeader.biPlanes = 1;
        info.bmiHeader.biBitCount = 32;
        info.bmiHeader.biCompression = BI_RGB.0;
        let mut bgra = vec![0u8; (width * height * 4) as usize];
        let lines = GetDIBits(
            memory_dc,
            bitmap,
            0,
            height,
            Some(bgra.as_mut_ptr() as *mut c_void),
            &mut info,
            DIB_RGB_COLORS,
        );
        let _ = DeleteObject(bitmap.into());
        let _ = DeleteDC(memory_dc);
        ReleaseDC(None, screen_dc);
        if lines == 0 {
            return Err("读取屏幕像素失败".to_string());
        }
        // BGRA 转 RGBA，供前端直接构造 ImageData
        for pixel in bgra.chunks_exact_mut(4) {
            pixel.swap(0, 2);
        }
        Ok(CaptureImage {
            seq: 0,
            origin_x,
            origin_y,
            width,
            height,
            rgba: bgra,
        })
    }
}

/// 打开剪贴板，桌面应用常见短暂占用，重试后再失败
unsafe fn open_clipboard_with_retry() -> Result<(), String> {
    let mut last_error = String::new();
    for _ in 0..10 {
        match OpenClipboard(None) {
            Ok(_) => return Ok(()),
            Err(error) => {
                last_error = error.to_string();
                std::thread::sleep(Duration::from_millis(15));
            }
        }
    }
    Err(format!("打开剪贴板失败: {}", last_error))
}

/// 剪贴板关闭守卫，保证异常路径也会释放占用
struct ClipboardGuard;

impl Drop for ClipboardGuard {
    fn drop(&mut self) {
        unsafe {
            let _ = CloseClipboard();
        }
    }
}

/// 写入剪贴板：PNG 格式供现代应用优先读取，CF_DIBV5 作为通用兜底
fn write_png_to_clipboard(png_bytes: &[u8]) -> Result<(), String> {
    let decoded = image::load_from_memory_with_format(png_bytes, image::ImageFormat::Png)
        .map_err(|e| format!("解析截图失败: {}", e))?;
    let rgba = decoded.to_rgba8();
    let (width, height) = rgba.dimensions();
    if width == 0 || height == 0 {
        return Err("截图尺寸无效".to_string());
    }
    let dib = build_dibv5(rgba.as_raw(), width, height);
    unsafe {
        open_clipboard_with_retry()?;
        let _guard = ClipboardGuard;
        EmptyClipboard().map_err(|e| format!("清空剪贴板失败: {}", e))?;
        let png_format = RegisterClipboardFormatW(windows::core::w!("PNG"));
        if png_format != 0 {
            set_clipboard_data(png_format, png_bytes)?;
        }
        set_clipboard_data(CF_DIBV5.0 as u32, &dib)?;
    }
    Ok(())
}

/// 分配可移动全局内存并写入数据，成功后所有权移交剪贴板
unsafe fn set_clipboard_data(format: u32, data: &[u8]) -> Result<(), String> {
    let handle: HGLOBAL = GlobalAlloc(GMEM_MOVEABLE, data.len())
        .map_err(|e| format!("分配剪贴板内存失败: {}", e))?;
    let pointer = GlobalLock(handle);
    if pointer.is_null() {
        let _ = GlobalFree(Some(handle));
        return Err("锁定剪贴板内存失败".to_string());
    }
    std::ptr::copy_nonoverlapping(data.as_ptr(), pointer as *mut u8, data.len());
    let _ = GlobalUnlock(handle);
    match SetClipboardData(format, Some(HANDLE(handle.0))) {
        Ok(_) => Ok(()),
        Err(error) => {
            let _ = GlobalFree(Some(handle));
            Err(format!("写入剪贴板失败: {}", error))
        }
    }
}

/// 构造 CF_DIBV5 数据：124 字节头 + 自下而上的 BGRA 像素
fn build_dibv5(rgba: &[u8], width: u32, height: u32) -> Vec<u8> {
    let header_size = std::mem::size_of::<BITMAPV5HEADER>();
    let pixel_size = (width as usize) * (height as usize) * 4;
    let mut data = vec![0u8; header_size + pixel_size];
    let header = BITMAPV5HEADER {
        bV5Size: header_size as u32,
        bV5Width: width as i32,
        bV5Height: height as i32,
        bV5Planes: 1,
        bV5BitCount: 32,
        bV5Compression: BI_BITFIELDS,
        bV5SizeImage: pixel_size as u32,
        bV5RedMask: 0x00FF_0000,
        bV5GreenMask: 0x0000_FF00,
        bV5BlueMask: 0x0000_00FF,
        bV5AlphaMask: 0xFF00_0000,
        // LCS_sRGB 字面量，避免额外引入颜色管理常量
        bV5CSType: 0x7352_4742,
        ..Default::default()
    };
    unsafe {
        std::ptr::write_unaligned(data.as_mut_ptr() as *mut BITMAPV5HEADER, header);
    }
    let pixels = &mut data[header_size..];
    let row_bytes = (width as usize) * 4;
    for y in 0..height as usize {
        let source_row = (height as usize - 1 - y) * row_bytes;
        let target_row = y * row_bytes;
        for x in 0..width as usize {
            let source = source_row + x * 4;
            let target = target_row + x * 4;
            pixels[target] = rgba[source + 2];
            pixels[target + 1] = rgba[source + 1];
            pixels[target + 2] = rgba[source];
            pixels[target + 3] = rgba[source + 3];
        }
    }
    data
}

#[cfg(test)]
mod tests {
    use super::*;

    #[test]
    fn dibv5_header_size_matches_windows_layout() {
        assert_eq!(std::mem::size_of::<BITMAPV5HEADER>(), 124);
    }

    #[test]
    fn build_dibv5_writes_bottom_up_bgra_pixels() {
        // 2x2 图像：左上红、右上绿、左下蓝、右下白
        let rgba = vec![
            255, 0, 0, 255, 0, 255, 0, 255, //
            0, 0, 255, 255, 255, 255, 255, 255,
        ];
        let dib = build_dibv5(&rgba, 2, 2);
        let header_size = std::mem::size_of::<BITMAPV5HEADER>();
        assert_eq!(dib.len(), header_size + 16);
        let pixels = &dib[header_size..];
        // DIB 第一行对应图像最后一行，颜色通道为 BGRA
        assert_eq!(&pixels[0..4], &[255, 0, 0, 255]);
        assert_eq!(&pixels[4..8], &[255, 255, 255, 255]);
        assert_eq!(&pixels[8..12], &[0, 0, 255, 255]);
        assert_eq!(&pixels[12..16], &[0, 255, 0, 255]);
    }

    #[test]
    fn build_dibv5_sets_bitmap_header_fields() {
        let dib = build_dibv5(&[255, 0, 0, 255], 1, 1);
        let header = unsafe { &*(dib.as_ptr() as *const BITMAPV5HEADER) };
        assert_eq!(header.bV5Size, 124);
        assert_eq!(header.bV5Width, 1);
        assert_eq!(header.bV5Height, 1);
        assert_eq!(header.bV5BitCount, 32);
        assert_eq!(header.bV5Compression, BI_BITFIELDS);
        assert_eq!(header.bV5RedMask, 0x00FF_0000);
    }
}