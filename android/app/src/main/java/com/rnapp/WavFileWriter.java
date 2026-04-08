package com.rnapp;

import android.util.Log;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;

/**
 * WAV 文件格式处理工具
 * 将 PCM 数据转换为 WAV 格式文件
 */
public class WavFileWriter {
  private static final String TAG = "WavFileWriter";

  /**
   * PCM转WAV格式
   * 
   * @param pcmFile PCM数据文件
   * @param wavFile WAV输出文件
   * @param sampleRate 采样率 (Hz)
   * @param channels 声道数 (1=单声道, 2=立体声)
   * @param bitDepth 比特深度 (通常为16)
   * @return 是否成功
   */
  public static boolean convertPcmToWav(
      File pcmFile,
      File wavFile,
      int sampleRate,
      int channels,
      int bitDepth) {

    if (!pcmFile.exists()) {
      Log.e(TAG, "PCM文件不存在: " + pcmFile.getAbsolutePath());
      return false;
    }

    try {
      byte[] pcmData = readFile(pcmFile);
      return writeWavFile(wavFile, pcmData, sampleRate, channels, bitDepth);
    } catch (IOException e) {
      Log.e(TAG, "转换PCM到WAV失败: ", e);
      return false;
    }
  }

  /**
   * 将PCM数据写入WAV文件
   */
  public static boolean writeWavFile(
      File wavFile,
      byte[] pcmData,
      int sampleRate,
      int channels,
      int bitDepth) {

    try {
      int byteRate = sampleRate * channels * (bitDepth / 8);
      int blockAlign = channels * (bitDepth / 8);
      int dataSize = pcmData.length;
      int fileSize = 36 + dataSize;

      try (FileOutputStream fos = new FileOutputStream(wavFile)) {
        // WAV头
        fos.write("RIFF".getBytes());
        fos.write(intToBytes(fileSize, true));

        fos.write("WAVE".getBytes());

        // fmt 子块
        fos.write("fmt ".getBytes());
        fos.write(intToBytes(16, true)); // 子块大小

        // 格式类型 (1 = PCM)
        fos.write(shortToBytes((short) 1, true));
        // 声道数
        fos.write(shortToBytes((short) channels, true));
        // 采样率
        fos.write(intToBytes(sampleRate, true));
        // 字节率
        fos.write(intToBytes(byteRate, true));
        // 块对齐
        fos.write(shortToBytes((short) blockAlign, true));
        // 比特深度
        fos.write(shortToBytes((short) bitDepth, true));

        // data 子块
        fos.write("data".getBytes());
        fos.write(intToBytes(dataSize, true));
        fos.write(pcmData);
      }

      Log.i(TAG, "WAV文件创建成功: " + wavFile.getAbsolutePath());
      return true;
    } catch (IOException e) {
      Log.e(TAG, "写入WAV文件失败: ", e);
      return false;
    }
  }

  /**
   * 读取文件内容
   */
  private static byte[] readFile(File file) throws IOException {
    try (FileInputStream fis = new FileInputStream(file);
         ByteArrayOutputStream baos = new ByteArrayOutputStream()) {
      byte[] buffer = new byte[8192];
      int length;
      while ((length = fis.read(buffer)) > 0) {
        baos.write(buffer, 0, length);
      }
      return baos.toByteArray();
    }
  }

  /**
   * 整数转小端字节数组
   */
  private static byte[] intToBytes(int value, boolean littleEndian) {
    ByteBuffer bb = ByteBuffer.allocate(4);
    if (littleEndian) {
      bb.order(ByteOrder.LITTLE_ENDIAN);
    }
    bb.putInt(value);
    return bb.array();
  }

  /**
   * 短整数转小端字节数组
   */
  private static byte[] shortToBytes(short value, boolean littleEndian) {
    ByteBuffer bb = ByteBuffer.allocate(2);
    if (littleEndian) {
      bb.order(ByteOrder.LITTLE_ENDIAN);
    }
    bb.putShort(value);
    return bb.array();
  }

  /**
   * 获取WAV文件信息
   */
  public static WavInfo getWavInfo(File wavFile) {
    try {
      byte[] buffer = new byte[36];
      try (FileInputStream fis = new FileInputStream(wavFile)) {
        if (fis.read(buffer) < 36) {
          return null;
        }
      }

      ByteBuffer bb = ByteBuffer.wrap(buffer);
      bb.order(ByteOrder.LITTLE_ENDIAN);

      // 跳过 RIFF header (4 bytes) 和 size (4 bytes)
      bb.position(12);
      // 跳过 "fmt " (4 bytes)
      bb.position(16);
      // 跳过 fmt size (4 bytes)
      bb.position(20);

      short format = bb.getShort(); // offset 20
      short channels = bb.getShort(); // offset 22
      int sampleRate = bb.getInt(); // offset 24
      int byteRate = bb.getInt(); // offset 28
      short blockAlign = bb.getShort(); // offset 32
      short bitDepth = bb.getShort(); // offset 34

      return new WavInfo(format, channels, sampleRate, byteRate, blockAlign, bitDepth);
    } catch (IOException e) {
      Log.e(TAG, "读取WAV信息失败: ", e);
      return null;
    }
  }

  /**
   * WAV文件信息类
   */
  public static class WavInfo {
    public short format;
    public short channels;
    public int sampleRate;
    public int byteRate;
    public short blockAlign;
    public short bitDepth;

    public WavInfo(short format, short channels, int sampleRate, int byteRate, short blockAlign, short bitDepth) {
      this.format = format;
      this.channels = channels;
      this.sampleRate = sampleRate;
      this.byteRate = byteRate;
      this.blockAlign = blockAlign;
      this.bitDepth = bitDepth;
    }

    @Override
    public String toString() {
      return "WavInfo{" +
          "channels=" + channels +
          ", sampleRate=" + sampleRate +
          ", bitDepth=" + bitDepth +
          '}';
    }
  }
}
