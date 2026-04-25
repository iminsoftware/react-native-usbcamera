# react-native-usbcamera TODO

## 待解决

1. **targetSdkVersion 兼容性** — 当前 example 使用 targetSdk 27。targetSdk 34 下 USB 权限请求在 iMin Android 13 设备上无法弹出系统对话框（BroadcastReceiver 立刻收到 permission_granted=false）。已尝试 FLAG_MUTABLE + RECEIVER_EXPORTED 无效。Flutter 插件因为也用 targetSdk 27 所以没有此问题。需要在 Android 15 设备上验证。

2. **拍照存储路径** — Android 13+ 不支持 WRITE_EXTERNAL_STORAGE，拍照保存到 /DCIM/Camera/ 会失败。需要改用 MediaStore API 或 app 私有目录。

3. **npm 发布** — 完善 package.json、README，发布到 npm。
