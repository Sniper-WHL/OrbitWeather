# OrbitWeather · 像素天气钟

把一部闲置的安卓手机横放在桌上，让珠海的海湾陪你看时间。日落时桥边的云会变成橙粉色，入夜后航标和车灯在海面上闪动。轻点右侧海面，看看船边的涟漪。

**[下载 Android 安装包](https://github.com/Sniper-WHL/OrbitWeather/releases/latest/download/OrbitWeather.apk)**　·　[版本记录](https://github.com/Sniper-WHL/OrbitWeather/releases)　·　[校验文件](https://github.com/Sniper-WHL/OrbitWeather/releases/latest/download/SHA256SUMS.txt)

支持 Android 8.0 及以上版本。横屏运行，默认珠海，使用北京时间。无需账号或定位权限。

![像素天气钟主画面，傍晚的海湾上有帆船，左侧显示时间、气温和风力](docs/home.png)

*上图是 1.2 的实机画面。天气数据由 [Open-Meteo](https://open-meteo.com/) 提供，采用 [CC BY 4.0](https://creativecommons.org/licenses/by/4.0/)。1.2.1 在底部风力旁增加了小号信息图标。*

## 同一片海湾

| 晚霞 | 雨天 | 星夜 |
| :---: | :---: | :---: |
| [![桥边的晚霞和白帆船](docs/dusk.png)](docs/dusk.png) | [![雨幕中的渡轮和帆船](docs/rain.png)](docs/rain.png) | [![星夜下的海湾和航标](docs/night.png)](docs/night.png) |

这三张图展示了程序绘制的场景底图。天空的明暗跟随所选地点的日出日落，风力会影响帆船和水面的起伏。白帆船、双桅帆船、渔船、渡轮和货轮分时经过。换城市后，海湾依旧是珠海，天气和日照随城市变化。

## 怎么用

| 轻点位置 | 操作 |
| --- | --- |
| 左上角城市名 | 从 24 个内置地点中选择，包含珠海各区、港澳、深圳、广州等 |
| 大号时间 | 显示或隐藏秒数 |
| 气温或底部天气栏 | 查看当前和接下来 6 小时的天气、七天预报、降水概率及日出日落 |
| 右侧海面 | 泛起涟漪。开启场景动画后可用，夜里有蓝色微光 |
| 右上角齿轮 | 控制常亮、动画、秒数、夜间调暗，或预览 11 种天气和光照场景 |
| 风力旁或预报标题旁的 ⓘ | 查看天气数据说明、提供方和许可链接 |

![珠海天气预报，分小时和每日显示天气图标、温度及降水概率](docs/forecast.png)

*预报页为 1.2 的历史截图，图中数据由 [Open-Meteo](https://open-meteo.com/) 提供，采用 [CC BY 4.0](https://creativecommons.org/licenses/by/4.0/)。*

常亮只在应用打开时生效。开启夜间调暗后，主画面在 22:00 至次日 06:30 降低亮度。预览时可用左右箭头切换，点「返回实况」退出。

## 联网与隐私

应用仅声明 `INTERNET` 权限。它通过 HTTPS 将所选地点的预设经纬度发给 [Open-Meteo](https://open-meteo.com/)，不读取手机 GPS。设置和天气缓存保存在本机。

在前台时，应用约每 15 分钟更新一次天气。可在预报页点「刷新」。断网时继续走时，并显示最近一次可用天气和更新时间。缓存超过 24 小时后，旧读数会隐藏，重新联网后自动重试。

## 从源码构建

在 Windows 上准备 PowerShell 7、JDK 21、Android SDK Platform 36 和 Build Tools 36.0.0。将 `JAVA_HOME` 指向 JDK，将 `ANDROID_HOME` 指向 SDK。克隆仓库或解压源码后，在含有 `build.ps1` 的目录执行以下命令。

~~~powershell
# 编译、签名并校验 OrbitWeather.apk
pwsh -File ./build.ps1

# 仅使用 JDK 测试像素场景、时钟与海面交互
pwsh -File ./test.ps1
~~~

独立克隆默认在仓库根目录生成 `OrbitWeather.apk`。可以通过 `-OutFile` 指定 APK 文件路径，目标目录需已存在。测试生成的预览图在 `tmp/` 下，脚本会输出具体目录。

首次构建会在 `private/` 生成自己的签名和由 Windows 当前用户保护的密码文件。请妥善保留，勿上传。自行生成的签名与 GitHub 发布版不同，不能互相覆盖安装。

核对已下载的发布版时，用 `Get-FileHash -Algorithm SHA256 -LiteralPath .\OrbitWeather.apk`，与同一版本的 `SHA256SUMS.txt` 比对。

## 源码导览

- [Coast.java](app/src/Coast.java) 和 [Harbor.java](app/src/Harbor.java) 绘制天空、海岸、船只和水面互动。
- [Pixels.java](app/src/Pixels.java) 和 [Marks.java](app/src/Marks.java) 处理 480 × 216 像素画布、时钟数字和天气图标。
- [Dashboard.java](app/src/Dashboard.java) 负责横屏布局、光照变化和触摸操作。
- [Main.java](app/src/Main.java) 管理应用生命周期、刷新和本地缓存。[Weather.java](app/src/Weather.java) 包含城市列表、天气请求与解析逻辑。

## 许可与致谢

- 原创代码与像素画采用 [MIT 许可](LICENSE)，再分发时请保留版权及许可声明。
- [Fusion Pixel Font](https://github.com/TakWolf/fusion-pixel-font) 使用 [SIL OFL 1.1](app/assets/OFL.txt)。随附的[字体来源许可](app/assets/LICENSES)保留了各自的版权说明。
- [Open-Meteo 天气数据](https://open-meteo.com/en/licence)采用 [CC BY 4.0](https://creativecommons.org/licenses/by/4.0/)。应用将温度取整，将天气代码转换为中文和图标，将风速换算为风级，并以北京时间显示结果。
- 当前版本连接的免费 API 仅供非商业用途。若把代码用于商业应用，请按 [Open-Meteo 服务条款](https://open-meteo.com/en/terms) 更换为满足用途的服务。APK 中也包含[第三方说明](app/assets/NOTICE.txt)及许可文本。
