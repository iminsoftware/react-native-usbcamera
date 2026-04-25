package com.jiangdg.usbcamera

import android.graphics.Color
import android.view.Gravity
import android.widget.FrameLayout
import com.facebook.react.uimanager.SimpleViewManager
import com.facebook.react.uimanager.ThemedReactContext
import com.jiangdg.ausbc.widget.AspectRatioTextureView

class UsbCameraViewManager : SimpleViewManager<FrameLayout>() {

    override fun getName() = "UsbCameraPreview"

    override fun createViewInstance(reactContext: ThemedReactContext): FrameLayout {
        val container = FrameLayout(reactContext)
        container.setBackgroundColor(Color.BLACK)

        val cameraView = AspectRatioTextureView(reactContext)
        container.addView(cameraView, FrameLayout.LayoutParams(
            FrameLayout.LayoutParams.MATCH_PARENT,
            FrameLayout.LayoutParams.MATCH_PARENT,
            Gravity.CENTER
        ))

        // Register the view with the module so openCamera can use it
        UsbCameraModule.instance?.cameraView = cameraView

        return container
    }
}
