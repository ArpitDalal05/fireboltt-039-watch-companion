package com.crrepa.ble.lzo;

public class MiniLzoHelper {
    static {
        System.loadLibrary("minilzo");
    }

    public native int compress(String inputPath, String outputPath);
}
