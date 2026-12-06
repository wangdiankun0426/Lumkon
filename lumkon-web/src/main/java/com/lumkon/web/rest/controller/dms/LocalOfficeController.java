package com.lumkon.web.rest.controller.dms;

import com.lumkon.common.bean.base.PageResult;
import com.lumkon.common.bean.base.ResultData;
import com.lumkon.common.bean.dms.dto.LocalOfficeTicket;
import com.lumkon.common.bean.dms.query.DocumentQuery;
import com.lumkon.common.bean.dms.result.DocumentResult;
import com.lumkon.common.utils.JsonUtil;
import com.lumkon.config.aspectj.annotation.RequiresPermi;
import com.lumkon.dms.service.ILocalOfficeService;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import java.io.BufferedInputStream;
import java.io.BufferedOutputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;

/**
 * +++/\_/\
 * + ( °w° )=
 * +++)   (  //
 * + (__ __)//
 *
 * @author wangdiankun
 * @since 2026-12-05 23:30:00
 * 文档本地 Office 编辑接口，供 Word 插件按访问令牌调用
 */
@RestController
@RequestMapping("dms/localEdit")
public class LocalOfficeController {
    @Autowired
    private ILocalOfficeService localOfficeService;

    /**
     * 分页查询可编辑文档
     * @param query 查询参数
     * @return 文档列表
     */
    @RequiresPermi({"dms:document:query", "dms:myDocument:query"})
    @GetMapping("documents")
    public ResultData<PageResult<DocumentResult>> pageDocumentList(DocumentQuery query) {
        return localOfficeService.pageDocumentList(query);
    }

    /**
     * 准备本地 Office 编辑，校验文档并签发凭证
     * @param docId 文档id
     * @return 编辑凭证
     */
    @RequiresPermi({"dms:document:update", "dms:myDocument:update"})
    @PostMapping("prepare")
    public ResultData<LocalOfficeTicket> prepare(@RequestParam(value = "docId", required = false) Long docId) {
        return localOfficeService.prepare(docId);
    }

    /**
     * 按凭证下载文档副本，失败时返回 JSON 错误体
     * @param token 编辑凭证
     * @param response 响应
     * @throws IOException 写出异常
     */
    @RequiresPermi({"dms:document:download", "dms:myDocument:download"})
    @GetMapping("download")
    public void download(@RequestParam(value = "token", required = false) String token,
                         HttpServletResponse response) throws IOException {
        ResultData<DocumentResult> result = localOfficeService.download(token);
        if (result.getCode() != ResultData.OK) {
            this.writeJson(response, result);
            return;
        }
        DocumentResult document = result.getData();
        File file = new File(document.getPath());
        String fileName = URLEncoder.encode(document.getName(), StandardCharsets.UTF_8).replace("+", "%20");
        response.setCharacterEncoding("UTF-8");
        response.setContentType("application/octet-stream");
        response.addHeader("Content-Disposition", "attachment;filename=" + fileName);
        response.addHeader("Content-Length", String.valueOf(file.length()));
        response.addHeader("X-Lumkon-Version", String.valueOf(document.getVersionNo()));
        try (InputStream inputStream = new BufferedInputStream(new FileInputStream(file));
             OutputStream outputStream = new BufferedOutputStream(response.getOutputStream())) {
            byte[] buffer = new byte[8192];
            int length = inputStream.read(buffer);
            while (length != -1) {
                outputStream.write(buffer, 0, length);
                length = inputStream.read(buffer);
            }
            outputStream.flush();
        }
    }

    /**
     * 按凭证上传保存并生成新版本
     * @param token 编辑凭证
     * @param file 上传文件
     * @param name 文档名称，为空时取上传文件名
     * @param versionNo 客户端保存前持有的版本号
     * @return 新版本号
     */
    @RequiresPermi({"dms:document:update", "dms:myDocument:update"})
    @PostMapping("upload")
    public ResultData<Integer> upload(@RequestParam(value = "token", required = false) String token,
                                      @RequestParam(value = "file", required = false) MultipartFile file,
                                      @RequestParam(value = "name", required = false) String name,
                                      @RequestParam(value = "versionNo", required = false) Integer versionNo) {
        return localOfficeService.upload(token, file, name, versionNo);
    }

    /**
     * 释放编辑凭证
     * @param token 编辑凭证
     * @return 释放结果
     */
    @PostMapping("release")
    public ResultData<Void> release(@RequestParam(value = "token", required = false) String token) {
        return localOfficeService.release(token);
    }

    /**
     * 输出 JSON 错误体
     * @param response 响应
     * @param result 结果
     * @throws IOException 写出异常
     */
    private void writeJson(HttpServletResponse response, ResultData<?> result) throws IOException {
        response.setStatus(HttpServletResponse.SC_OK);
        response.setCharacterEncoding("UTF-8");
        response.setContentType("application/json");
        response.getWriter().print(JsonUtil.toString(result));
    }
}
