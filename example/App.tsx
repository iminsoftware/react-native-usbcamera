import React, {useEffect, useState, useCallback} from 'react';
import {
  View,
  Text,
  TouchableOpacity,
  StyleSheet,
  Alert,
} from 'react-native';
import {UsbCameraModule, UsbCameraPreview} from 'react-native-usbcamera';
import type {CameraEvent} from 'react-native-usbcamera';

const App = () => {
  const [isCameraOpened, setIsCameraOpened] = useState(false);
  const [isCapturing, setIsCapturing] = useState(false);
  const [statusText, setStatusText] = useState('Waiting for USB camera...');

  const handleEvent = useCallback((event: CameraEvent) => {
    console.log('Camera event:', event);
    switch (event.event) {
      case 'onAttachDev':
        setStatusText(`Device attached: ${event.deviceId}`);
        if (event.deviceId != null) {
          
          UsbCameraModule.requestPermission(event.deviceId);
        }
        break;
      case 'onDetachDev':
        setIsCameraOpened(false);
        setStatusText('Device detached');
        break;
      case 'onConnectDev':
        setStatusText(`Opening camera...`);
        if (event.deviceId != null) {
          UsbCameraModule.openCamera(event.deviceId);
        }
        break;
      case 'onCameraState':
        if (event.state === 'opened') {
          setIsCameraOpened(true);
          setStatusText('Camera opened');
        } else if (event.state === 'closed') {
          setIsCameraOpened(false);
          setStatusText('Camera closed');
        } else if (event.state === 'error') {
          setIsCameraOpened(false);
          setStatusText(`Error: ${event.message}`);
        }
        break;
      case 'onCaptureComplete':
        setIsCapturing(false);
        Alert.alert('Saved', event.path || '');
        break;
      case 'onCaptureError':
        setIsCapturing(false);
        Alert.alert('Error', event.error || '');
        break;
      case 'onCaptureBegin':
        if (event.type === 'video') setIsCapturing(true);
        break;
    }
  }, []);

  useEffect(() => {
    const sub = UsbCameraModule.addListener(handleEvent);
    UsbCameraModule.registerUsb();
    return () => {
      sub.remove();
      UsbCameraModule.closeCamera();
      UsbCameraModule.unregisterUsb();
    };
  }, [handleEvent]);

  return (
    <View style={styles.container}>
      <View style={styles.preview}>
        <UsbCameraPreview style={StyleSheet.absoluteFill} />
        {!isCameraOpened && (
          <View style={styles.overlay}>
            <Text style={styles.overlayText}>{statusText}</Text>
          </View>
        )}
      </View>
      <View style={styles.controls}>
        <TouchableOpacity
          style={[styles.btn, !isCameraOpened && styles.btnOff]}
          disabled={!isCameraOpened}
          onPress={() => UsbCameraModule.captureImage()}>
          <Text style={styles.btnText}>📷 Photo</Text>
        </TouchableOpacity>
        <TouchableOpacity
          style={[styles.btn, !isCameraOpened && styles.btnOff]}
          disabled={!isCameraOpened}
          onPress={() =>
            isCapturing
              ? UsbCameraModule.captureVideoStop()
              : UsbCameraModule.captureVideoStart()
          }>
          <Text style={styles.btnText}>{isCapturing ? '⏹ Stop' : '🎥 Video'}</Text>
        </TouchableOpacity>
      </View>
      <Text style={styles.status}>{statusText}</Text>
    </View>
  );
};

const styles = StyleSheet.create({
  container: {flex: 1, backgroundColor: '#000'},
  preview: {flex: 1},
  overlay: {...StyleSheet.absoluteFillObject, justifyContent: 'center', alignItems: 'center'},
  overlayText: {color: '#fff8', fontSize: 16},
  controls: {flexDirection: 'row', justifyContent: 'center', gap: 16, padding: 12},
  btn: {backgroundColor: '#333', paddingHorizontal: 20, paddingVertical: 10, borderRadius: 8},
  btnOff: {opacity: 0.4},
  btnText: {color: '#fff', fontSize: 14},
  status: {color: '#888', fontSize: 12, textAlign: 'center', paddingBottom: 8},
});

export default App;
