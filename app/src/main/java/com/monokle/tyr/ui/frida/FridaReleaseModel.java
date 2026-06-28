package com.monokle.tyr.ui.frida;
public class FridaReleaseModel {
    public String name;
    public String tag;
    public String downloadUrl;
    public String fileName;

    public FridaReleaseModel(String name, String tag, String downloadUrl, String fileName) {
        this.name = name;
        this.tag = tag;
        this.downloadUrl = downloadUrl;
        this.fileName = fileName;
    }


}