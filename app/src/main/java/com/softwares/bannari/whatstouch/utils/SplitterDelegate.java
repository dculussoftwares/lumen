package com.softwares.bannari.whatstouch.utils;

public interface SplitterDelegate {
    void completed();
    void progress(double progress);
    void parts(long parts);
    void started();
}
