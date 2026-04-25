export interface UsbDevice {
  deviceId: number;
  deviceName: string;
  vendorId: number;
  productId: number;
  productName: string;
}

export interface PreviewSize {
  width: number;
  height: number;
}

export interface CameraRequest {
  previewWidth?: number;
  previewHeight?: number;
  renderMode?: 'opengl' | 'normal';
  previewFormat?: 'mjpeg' | 'yuyv';
  rotateAngle?: 0 | 90 | 180 | 270;
}

export interface CameraEvent {
  event: string;
  deviceId?: number;
  state?: string;
  message?: string;
  path?: string;
  error?: string;
  type?: string;
}
