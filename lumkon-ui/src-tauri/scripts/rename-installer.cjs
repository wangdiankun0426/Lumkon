/**
 * 将 Tauri NSIS 安装包重命名为 lumkon_<version>_x64-setup.exe，
 * 并清理 target/release/bundle 下历史版本的安装包，只保留本次产物
 * 应用安装后的显示名仍由 tauri.conf.json 的 productName 决定
 */
const fs = require('fs')
const path = require('path')
const {cleanInstaller} = require('./clean-artifacts.cjs')

const pkg = require('../../package.json')
const nsisDir = path.join(__dirname, '..', 'target', 'release', 'bundle', 'nsis')
const targetName = `lumkon_${pkg.version}_x64-setup.exe`
const targetPath = path.join(nsisDir, targetName)

if (!fs.existsSync(nsisDir)) {
  console.error('[rename-installer] NSIS bundle 目录不存在：', nsisDir)
  process.exit(1)
}

// 目录里可能残留上一轮已改名的 lumkon_*.exe 与更早版本的原始包，按修改时间取本次构建产物
const built = fs
  .readdirSync(nsisDir)
  .filter(file => /x64-setup\.exe$/i.test(file))
  .map(file => ({file, mtime: fs.statSync(path.join(nsisDir, file)).mtimeMs}))
  .sort((a, b) => b.mtime - a.mtime)[0]

if (!built) {
  console.error('[rename-installer] 未找到本次构建的安装包文件')
  process.exit(1)
}

// productName 是大写开头的 Lumkon，产物名与目标名只差大小写；
// Windows 大小写不敏感但保留磁盘原名，逐字符比对才知道是否真的改过名
if (built.file !== targetName) {
  fs.renameSync(path.join(nsisDir, built.file), targetPath)
  console.log(`[rename-installer] ${built.file} -> ${targetName}`)
} else {
  console.log(`[rename-installer] 已是目标文件名：${targetName}`)
}

cleanInstaller(targetPath)
