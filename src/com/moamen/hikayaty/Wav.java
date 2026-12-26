package com.moamen.hikayaty;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileOutputStream;

public class Wav {
  /** Wrap 16-bit little-endian PCM in a WAV header. */
  public static byte[] fromPcm(byte[] pcm, int sampleRate, int channels) {
    int byteRate = sampleRate * channels * 2;
    ByteArrayOutputStream out = new ByteArrayOutputStream(44 + pcm.length);
    out.write('R'); out.write('I'); out.write('F'); out.write('F');
    writeInt(out, 36 + pcm.length);
    out.write('W'); out.write('A'); out.write('V'); out.write('E');
    out.write('f'); out.write('m'); out.write('t'); out.write(' ');
    writeInt(out, 16);
    writeShort(out, 1);
    writeShort(out, channels);
    writeInt(out, sampleRate);
    writeInt(out, byteRate);
    writeShort(out, channels * 2);
    writeShort(out, 16);
    out.write('d'); out.write('a'); out.write('t'); out.write('a');
    writeInt(out, pcm.length);
    out.write(pcm, 0, pcm.length);
    return out.toByteArray();
  }
  private static void writeInt(ByteArrayOutputStream o, int v) {
    o.write(v & 0xff); o.write((v >> 8) & 0xff); o.write((v >> 16) & 0xff); o.write((v >> 24) & 0xff);
  }
  private static void writeShort(ByteArrayOutputStream o, int v) {
    o.write(v & 0xff); o.write((v >> 8) & 0xff);
  }
  public static void save(File f, byte[] wav) throws Exception {
    FileOutputStream out = new FileOutputStream(f); out.write(wav); out.close();
  }
}
