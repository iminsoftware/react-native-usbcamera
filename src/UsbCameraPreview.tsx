import React from 'react';
import { requireNativeComponent, Platform, View, StyleSheet } from 'react-native';
import type { ViewStyle } from 'react-native';

interface UsbCameraPreviewProps {
  style?: ViewStyle;
}

const NativeCameraView =
  Platform.OS === 'android'
    ? requireNativeComponent<UsbCameraPreviewProps>('UsbCameraPreview')
    : null;

const UsbCameraPreview: React.FC<UsbCameraPreviewProps> = ({ style }) => {
  if (!NativeCameraView) {
    return <View style={[styles.placeholder, style]} />;
  }
  return <NativeCameraView style={[styles.preview, style]} />;
};

const styles = StyleSheet.create({
  preview: {
    flex: 1,
    backgroundColor: '#000',
  },
  placeholder: {
    flex: 1,
    backgroundColor: '#000',
  },
});

export default UsbCameraPreview;
