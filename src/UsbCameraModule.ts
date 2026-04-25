import { NativeModules, NativeEventEmitter, Platform } from 'react-native';
import type { UsbDevice, PreviewSize, CameraRequest, CameraEvent } from './types';

const LINKING_ERROR =
  `The package 'react-native-usbcamera' doesn't seem to be linked. Make sure:\n\n` +
  '- You rebuilt the app after installing the package\n' +
  '- You are not using Expo Go\n';

const NativeUsbCamera = NativeModules.UsbCameraModule
  ? NativeModules.UsbCameraModule
  : new Proxy(
      {},
      {
        get() {
          throw new Error(LINKING_ERROR);
        },
      }
    );

const eventEmitter = new NativeEventEmitter(NativeUsbCamera);

const UsbCameraModule = {
  // Event listener
  addListener(callback: (event: CameraEvent) => void) {
    return eventEmitter.addListener('onCameraEvent', callback);
  },

  // Lifecycle
  registerUsb(): Promise<boolean> {
    return NativeUsbCamera.registerUsb();
  },
  unregisterUsb(): Promise<boolean> {
    return NativeUsbCamera.unregisterUsb();
  },

  // Device management
  getDeviceList(): Promise<UsbDevice[]> {
    return NativeUsbCamera.getDeviceList();
  },
  hasPermission(deviceId: number): Promise<boolean> {
    return NativeUsbCamera.hasPermission(deviceId);
  },
  requestPermission(deviceId: number): Promise<boolean> {
    return NativeUsbCamera.requestPermission(deviceId);
  },

  // Camera control
  openCamera(deviceId: number, request?: CameraRequest): Promise<void> {
    return NativeUsbCamera.openCamera(
      deviceId,
      request?.previewWidth ?? 640,
      request?.previewHeight ?? 480,
      request?.renderMode ?? 'opengl',
      request?.previewFormat ?? 'mjpeg',
      request?.rotateAngle ?? 0
    );
  },
  closeCamera(deviceId?: number): Promise<boolean> {
    return NativeUsbCamera.closeCamera(deviceId ?? -1);
  },
  isCameraOpened(): Promise<boolean> {
    return NativeUsbCamera.isCameraOpened();
  },

  // Capture
  captureImage(path?: string): Promise<boolean> {
    return NativeUsbCamera.captureImage(path ?? '');
  },
  captureVideoStart(path?: string, durationInSec?: number): Promise<boolean> {
    return NativeUsbCamera.captureVideoStart(path ?? '', durationInSec ?? 0);
  },
  captureVideoStop(): Promise<boolean> {
    return NativeUsbCamera.captureVideoStop();
  },
  captureAudioStart(path?: string): Promise<boolean> {
    return NativeUsbCamera.captureAudioStart(path ?? '');
  },
  captureAudioStop(): Promise<boolean> {
    return NativeUsbCamera.captureAudioStop();
  },

  // Preview
  getAllPreviewSizes(): Promise<PreviewSize[]> {
    return NativeUsbCamera.getAllPreviewSizes();
  },
  updateResolution(width: number, height: number): Promise<boolean> {
    return NativeUsbCamera.updateResolution(width, height);
  },
  setRotateType(angle: number): Promise<boolean> {
    return NativeUsbCamera.setRotateType(angle);
  },

  // Parameters
  setBrightness(value: number): Promise<boolean> { return NativeUsbCamera.setBrightness(value); },
  getBrightness(): Promise<number> { return NativeUsbCamera.getBrightness(); },
  setContrast(value: number): Promise<boolean> { return NativeUsbCamera.setContrast(value); },
  getContrast(): Promise<number> { return NativeUsbCamera.getContrast(); },
  setZoom(value: number): Promise<boolean> { return NativeUsbCamera.setZoom(value); },
  getZoom(): Promise<number> { return NativeUsbCamera.getZoom(); },
  setGain(value: number): Promise<boolean> { return NativeUsbCamera.setGain(value); },
  getGain(): Promise<number> { return NativeUsbCamera.getGain(); },
  setGamma(value: number): Promise<boolean> { return NativeUsbCamera.setGamma(value); },
  getGamma(): Promise<number> { return NativeUsbCamera.getGamma(); },
  setSharpness(value: number): Promise<boolean> { return NativeUsbCamera.setSharpness(value); },
  getSharpness(): Promise<number> { return NativeUsbCamera.getSharpness(); },
  setSaturation(value: number): Promise<boolean> { return NativeUsbCamera.setSaturation(value); },
  getSaturation(): Promise<number> { return NativeUsbCamera.getSaturation(); },
  setHue(value: number): Promise<boolean> { return NativeUsbCamera.setHue(value); },
  getHue(): Promise<number> { return NativeUsbCamera.getHue(); },
  setAutoFocus(enable: boolean): Promise<boolean> { return NativeUsbCamera.setAutoFocus(enable); },
  setAutoWhiteBalance(enable: boolean): Promise<boolean> { return NativeUsbCamera.setAutoWhiteBalance(enable); },

  // Effects
  addRenderEffect(effectId: number): Promise<boolean> { return NativeUsbCamera.addRenderEffect(effectId); },
  removeRenderEffect(effectId: number): Promise<boolean> { return NativeUsbCamera.removeRenderEffect(effectId); },
  updateRenderEffect(classifyId: number, effectId?: number): Promise<boolean> {
    return NativeUsbCamera.updateRenderEffect(classifyId, effectId ?? -1);
  },

  // Mic
  startPlayMic(): Promise<boolean> { return NativeUsbCamera.startPlayMic(); },
  stopPlayMic(): Promise<boolean> { return NativeUsbCamera.stopPlayMic(); },
};

export default UsbCameraModule;
