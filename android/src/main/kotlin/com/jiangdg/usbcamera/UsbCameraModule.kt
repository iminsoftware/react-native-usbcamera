package com.jiangdg.usbcamera

import android.hardware.usb.UsbDevice
import android.os.Handler
import android.os.Looper
import com.facebook.react.bridge.*
import com.facebook.react.modules.core.DeviceEventManagerModule
import com.jiangdg.ausbc.MultiCameraClient
import com.jiangdg.ausbc.callback.*
import com.jiangdg.ausbc.camera.CameraUVC
import com.jiangdg.ausbc.camera.bean.CameraRequest
import com.jiangdg.ausbc.render.effect.AbstractEffect
import com.jiangdg.ausbc.render.effect.EffectBlackWhite
import com.jiangdg.ausbc.render.effect.EffectSoul
import com.jiangdg.ausbc.render.effect.EffectZoom
import com.jiangdg.ausbc.render.env.RotateType

class UsbCameraModule(private val reactContext: ReactApplicationContext) :
    ReactContextBaseJavaModule(reactContext) {

    private var mCameraClient: MultiCameraClient? = null
    private var mCurrentCamera: CameraUVC? = null
    private val mCameraMap = hashMapOf<Int, CameraUVC>()
    private val mainHandler = Handler(Looper.getMainLooper())

    // Reference to the native view for rendering
    internal var cameraView: com.jiangdg.ausbc.widget.AspectRatioTextureView? = null

    override fun getName() = "UsbCameraModule"

    private fun sendEvent(params: WritableMap) {
        reactContext
            .getJSModule(DeviceEventManagerModule.RCTDeviceEventEmitter::class.java)
            .emit("onCameraEvent", params)
    }

    private fun sendEvent(event: String, extra: WritableMap? = null) {
        val params = Arguments.createMap().apply {
            putString("event", event)
            extra?.let { merge(it) }
        }
        sendEvent(params)
    }

    // ==================== Lifecycle ====================

    @ReactMethod
    fun registerUsb(promise: Promise) {
        mainHandler.post {
            val activity = currentActivity ?: run {
                promise.reject("NO_ACTIVITY", "Activity not available")
                return@post
            }
            mCameraClient = MultiCameraClient(activity, object : IDeviceConnectCallBack {
                override fun onAttachDev(device: UsbDevice?) {
                    device ?: return
                    if (!mCameraMap.containsKey(device.deviceId)) {
                        mCameraMap[device.deviceId] = CameraUVC(activity, device)
                    }
                    mainHandler.post {
                        sendEvent(Arguments.createMap().apply {
                            putString("event", "onAttachDev")
                            putInt("deviceId", device.deviceId)
                            putString("deviceName", device.deviceName)
                            putInt("vendorId", device.vendorId)
                            putInt("productId", device.productId)
                            putString("productName", device.productName ?: "")
                        })
                    }
                }
                override fun onDetachDec(device: UsbDevice?) {
                    device ?: return
                    mCameraMap.remove(device.deviceId)?.setUsbControlBlock(null)
                    if (mCurrentCamera?.getUsbDevice()?.deviceId == device.deviceId) {
                        mCurrentCamera = null
                    }
                    mainHandler.post {
                        sendEvent(Arguments.createMap().apply {
                            putString("event", "onDetachDev")
                            putInt("deviceId", device.deviceId)
                        })
                    }
                }
                override fun onConnectDev(device: UsbDevice?, ctrlBlock: com.jiangdg.usb.USBMonitor.UsbControlBlock?) {
                    device ?: return; ctrlBlock ?: return
                    mCameraMap[device.deviceId]?.setUsbControlBlock(ctrlBlock)
                    mainHandler.post {
                        sendEvent(Arguments.createMap().apply {
                            putString("event", "onConnectDev")
                            putInt("deviceId", device.deviceId)
                        })
                    }
                }
                override fun onDisConnectDec(device: UsbDevice?, ctrlBlock: com.jiangdg.usb.USBMonitor.UsbControlBlock?) {
                    device ?: return
                    mCameraMap[device.deviceId]?.closeCamera()
                    if (mCurrentCamera?.getUsbDevice()?.deviceId == device.deviceId) {
                        mCurrentCamera = null
                    }
                    mainHandler.post {
                        sendEvent(Arguments.createMap().apply {
                            putString("event", "onDisConnectDev")
                            putInt("deviceId", device.deviceId)
                        })
                    }
                }
                override fun onCancelDev(device: UsbDevice?) {
                    device ?: return
                    mainHandler.post {
                        sendEvent(Arguments.createMap().apply {
                            putString("event", "onCancelDev")
                            putInt("deviceId", device.deviceId)
                        })
                    }
                }
            })
            mCameraClient?.register()
            promise.resolve(true)
        }
    }

    @ReactMethod
    fun unregisterUsb(promise: Promise) {
        mCurrentCamera?.closeCamera()
        mCurrentCamera = null
        mCameraMap.values.forEach { it.closeCamera() }
        mCameraClient?.unRegister()
        mCameraClient?.destroy()
        mCameraClient = null
        mCameraMap.clear()
        promise.resolve(true)
    }

    // ==================== Device Management ====================

    @ReactMethod
    fun getDeviceList(promise: Promise) {
        val list = Arguments.createArray()
        mCameraMap.values.forEach { camera ->
            val dev = camera.getUsbDevice()
            list.pushMap(Arguments.createMap().apply {
                putInt("deviceId", dev.deviceId)
                putString("deviceName", dev.deviceName)
                putInt("vendorId", dev.vendorId)
                putInt("productId", dev.productId)
                putString("productName", dev.productName ?: "")
            })
        }
        promise.resolve(list)
    }

    @ReactMethod
    fun hasPermission(deviceId: Int, promise: Promise) {
        promise.resolve(mCameraClient?.hasPermission(mCameraMap[deviceId]?.getUsbDevice()) ?: false)
    }

    @ReactMethod
    fun requestPermission(deviceId: Int, promise: Promise) {
        mainHandler.post {
            val result = mCameraClient?.requestPermission(mCameraMap[deviceId]?.getUsbDevice()) ?: false
            promise.resolve(result)
        }
    }

    // ==================== Camera Control ====================

    @ReactMethod
    fun openCamera(deviceId: Int, previewWidth: Int, previewHeight: Int,
                   renderMode: String, previewFormat: String, rotateAngle: Int, promise: Promise) {
        val camera = mCameraMap[deviceId] ?: run {
            promise.reject("NOT_FOUND", "Camera not found for deviceId $deviceId")
            return
        }
        val view = cameraView ?: run {
            promise.reject("NO_VIEW", "Camera view not ready. Add UsbCameraPreview component first.")
            return
        }

        val cameraRequest = CameraRequest.Builder()
            .setPreviewWidth(previewWidth)
            .setPreviewHeight(previewHeight)
            .setRenderMode(
                if (renderMode == "normal") CameraRequest.RenderMode.NORMAL
                else CameraRequest.RenderMode.OPENGL
            )
            .setDefaultRotateType(
                when (rotateAngle) {
                    90 -> RotateType.ANGLE_90
                    180 -> RotateType.ANGLE_180
                    270 -> RotateType.ANGLE_270
                    else -> RotateType.ANGLE_0
                }
            )
            .setAudioSource(CameraRequest.AudioSource.SOURCE_AUTO)
            .setPreviewFormat(
                if (previewFormat == "yuyv") CameraRequest.PreviewFormat.FORMAT_YUYV
                else CameraRequest.PreviewFormat.FORMAT_MJPEG
            )
            .setAspectRatioShow(true)
            .setCaptureRawImage(false)
            .setRawPreviewData(false)
            .create()

        camera.setCameraStateCallBack(object : ICameraStateCallBack {
            override fun onCameraState(
                self: MultiCameraClient.ICamera,
                code: ICameraStateCallBack.State,
                msg: String?
            ) {
                val stateStr = when (code) {
                    ICameraStateCallBack.State.OPENED -> "opened"
                    ICameraStateCallBack.State.CLOSED -> "closed"
                    ICameraStateCallBack.State.ERROR -> "error"
                }
                mainHandler.post {
                    sendEvent(Arguments.createMap().apply {
                        putString("event", "onCameraState")
                        putInt("deviceId", deviceId)
                        putString("state", stateStr)
                        putString("message", msg ?: "")
                    })
                }
            }
        })

        camera.openCamera(view, cameraRequest)
        mCurrentCamera = camera
        promise.resolve(null)
    }

    @ReactMethod
    fun closeCamera(deviceId: Int, promise: Promise) {
        if (deviceId >= 0) {
            mCameraMap[deviceId]?.closeCamera()
            if (mCurrentCamera?.getUsbDevice()?.deviceId == deviceId) {
                mCurrentCamera = null
            }
        } else {
            mCurrentCamera?.closeCamera()
            mCurrentCamera = null
        }
        promise.resolve(true)
    }

    @ReactMethod
    fun isCameraOpened(promise: Promise) {
        promise.resolve(mCurrentCamera?.isCameraOpened() ?: false)
    }

    // ==================== Capture ====================

    @ReactMethod
    fun captureImage(path: String, promise: Promise) {
        val savePath = path.ifEmpty { null }
        mCurrentCamera?.captureImage(object : ICaptureCallBack {
            override fun onBegin() { mainHandler.post { sendEvent(Arguments.createMap().apply { putString("event", "onCaptureBegin"); putString("type", "image") }) } }
            override fun onError(error: String?) { mainHandler.post { sendEvent(Arguments.createMap().apply { putString("event", "onCaptureError"); putString("type", "image"); putString("error", error ?: "") }) } }
            override fun onComplete(p: String?) { mainHandler.post { sendEvent(Arguments.createMap().apply { putString("event", "onCaptureComplete"); putString("type", "image"); putString("path", p ?: "") }) } }
        }, savePath) ?: run { promise.reject("NO_CAMERA", "No camera opened"); return }
        promise.resolve(true)
    }

    @ReactMethod
    fun captureVideoStart(path: String, durationInSec: Int, promise: Promise) {
        val savePath = path.ifEmpty { null }
        mCurrentCamera?.captureVideoStart(object : ICaptureCallBack {
            override fun onBegin() { mainHandler.post { sendEvent(Arguments.createMap().apply { putString("event", "onCaptureBegin"); putString("type", "video") }) } }
            override fun onError(error: String?) { mainHandler.post { sendEvent(Arguments.createMap().apply { putString("event", "onCaptureError"); putString("type", "video"); putString("error", error ?: "") }) } }
            override fun onComplete(p: String?) { mainHandler.post { sendEvent(Arguments.createMap().apply { putString("event", "onCaptureComplete"); putString("type", "video"); putString("path", p ?: "") }) } }
        }, savePath, durationInSec.toLong()) ?: run { promise.reject("NO_CAMERA", "No camera opened"); return }
        promise.resolve(true)
    }

    @ReactMethod
    fun captureVideoStop(promise: Promise) {
        mCurrentCamera?.captureVideoStop()
        promise.resolve(true)
    }

    @ReactMethod
    fun captureAudioStart(path: String, promise: Promise) {
        val savePath = path.ifEmpty { null }
        mCurrentCamera?.captureAudioStart(object : ICaptureCallBack {
            override fun onBegin() { mainHandler.post { sendEvent(Arguments.createMap().apply { putString("event", "onCaptureBegin"); putString("type", "audio") }) } }
            override fun onError(error: String?) { mainHandler.post { sendEvent(Arguments.createMap().apply { putString("event", "onCaptureError"); putString("type", "audio"); putString("error", error ?: "") }) } }
            override fun onComplete(p: String?) { mainHandler.post { sendEvent(Arguments.createMap().apply { putString("event", "onCaptureComplete"); putString("type", "audio"); putString("path", p ?: "") }) } }
        }, savePath) ?: run { promise.reject("NO_CAMERA", "No camera opened"); return }
        promise.resolve(true)
    }

    @ReactMethod
    fun captureAudioStop(promise: Promise) {
        mCurrentCamera?.captureAudioStop()
        promise.resolve(true)
    }

    // ==================== Preview ====================

    @ReactMethod
    fun getAllPreviewSizes(promise: Promise) {
        val list = Arguments.createArray()
        mCurrentCamera?.getAllPreviewSizes()?.forEach { size ->
            list.pushMap(Arguments.createMap().apply {
                putInt("width", size.width)
                putInt("height", size.height)
            })
        }
        promise.resolve(list)
    }

    @ReactMethod
    fun updateResolution(width: Int, height: Int, promise: Promise) {
        mCurrentCamera?.updateResolution(width, height)
        promise.resolve(true)
    }

    @ReactMethod
    fun setRotateType(angle: Int, promise: Promise) {
        mCurrentCamera?.setRotateType(when (angle) {
            90 -> RotateType.ANGLE_90; 180 -> RotateType.ANGLE_180; 270 -> RotateType.ANGLE_270; else -> RotateType.ANGLE_0
        })
        promise.resolve(true)
    }

    // ==================== Parameters ====================

    @ReactMethod fun setBrightness(value: Int, promise: Promise) { mCurrentCamera?.setBrightness(value); promise.resolve(true) }
    @ReactMethod fun getBrightness(promise: Promise) { promise.resolve(mCurrentCamera?.getBrightness()) }
    @ReactMethod fun setContrast(value: Int, promise: Promise) { mCurrentCamera?.setContrast(value); promise.resolve(true) }
    @ReactMethod fun getContrast(promise: Promise) { promise.resolve(mCurrentCamera?.getContrast()) }
    @ReactMethod fun setZoom(value: Int, promise: Promise) { mCurrentCamera?.setZoom(value); promise.resolve(true) }
    @ReactMethod fun getZoom(promise: Promise) { promise.resolve(mCurrentCamera?.getZoom()) }
    @ReactMethod fun setGain(value: Int, promise: Promise) { mCurrentCamera?.setGain(value); promise.resolve(true) }
    @ReactMethod fun getGain(promise: Promise) { promise.resolve(mCurrentCamera?.getGain()) }
    @ReactMethod fun setGamma(value: Int, promise: Promise) { mCurrentCamera?.setGamma(value); promise.resolve(true) }
    @ReactMethod fun getGamma(promise: Promise) { promise.resolve(mCurrentCamera?.getGamma()) }
    @ReactMethod fun setSharpness(value: Int, promise: Promise) { mCurrentCamera?.setSharpness(value); promise.resolve(true) }
    @ReactMethod fun getSharpness(promise: Promise) { promise.resolve(mCurrentCamera?.getSharpness()) }
    @ReactMethod fun setSaturation(value: Int, promise: Promise) { mCurrentCamera?.setSaturation(value); promise.resolve(true) }
    @ReactMethod fun getSaturation(promise: Promise) { promise.resolve(mCurrentCamera?.getSaturation()) }
    @ReactMethod fun setHue(value: Int, promise: Promise) { mCurrentCamera?.setHue(value); promise.resolve(true) }
    @ReactMethod fun getHue(promise: Promise) { promise.resolve(mCurrentCamera?.getHue()) }
    @ReactMethod fun setAutoFocus(enable: Boolean, promise: Promise) { mCurrentCamera?.setAutoFocus(enable); promise.resolve(true) }
    @ReactMethod fun setAutoWhiteBalance(enable: Boolean, promise: Promise) { mCurrentCamera?.setAutoWhiteBalance(enable); promise.resolve(true) }

    // ==================== Effects ====================

    @ReactMethod
    fun addRenderEffect(effectId: Int, promise: Promise) {
        val ctx = currentActivity ?: run { promise.reject("NO_ACTIVITY", "Activity not available"); return }
        getEffectById(ctx, effectId)?.let { mCurrentCamera?.addRenderEffect(it); promise.resolve(true) }
            ?: promise.reject("NOT_FOUND", "Effect not found")
    }

    @ReactMethod
    fun removeRenderEffect(effectId: Int, promise: Promise) {
        val ctx = currentActivity ?: run { promise.reject("NO_ACTIVITY", "Activity not available"); return }
        getEffectById(ctx, effectId)?.let { mCurrentCamera?.removeRenderEffect(it); promise.resolve(true) }
            ?: promise.reject("NOT_FOUND", "Effect not found")
    }

    @ReactMethod
    fun updateRenderEffect(classifyId: Int, effectId: Int, promise: Promise) {
        val ctx = currentActivity ?: run { promise.reject("NO_ACTIVITY", "Activity not available"); return }
        val effect = if (effectId >= 0) getEffectById(ctx, effectId) else null
        mCurrentCamera?.updateRenderEffect(classifyId, effect)
        promise.resolve(true)
    }

    private fun getEffectById(ctx: android.content.Context, effectId: Int): AbstractEffect? = when (effectId) {
        EffectBlackWhite.ID -> EffectBlackWhite(ctx)
        EffectZoom.ID -> EffectZoom(ctx)
        EffectSoul.ID -> EffectSoul(ctx)
        else -> null
    }

    // ==================== Mic ====================

    @ReactMethod
    fun startPlayMic(promise: Promise) {
        mCurrentCamera?.startPlayMic(object : IPlayCallBack {
            override fun onBegin() { mainHandler.post { sendEvent(Arguments.createMap().apply { putString("event", "onPlayMicBegin") }) } }
            override fun onError(error: String) { mainHandler.post { sendEvent(Arguments.createMap().apply { putString("event", "onPlayMicError"); putString("error", error) }) } }
            override fun onComplete() { mainHandler.post { sendEvent(Arguments.createMap().apply { putString("event", "onPlayMicComplete") }) } }
        })
        promise.resolve(true)
    }

    @ReactMethod
    fun stopPlayMic(promise: Promise) {
        mCurrentCamera?.stopPlayMic()
        promise.resolve(true)
    }

    // Required for NativeEventEmitter
    @ReactMethod
    fun addListener(eventName: String) {}

    @ReactMethod
    fun removeListeners(count: Int) {}

    companion object {
        internal var instance: UsbCameraModule? = null
    }

    init {
        instance = this
    }
}
