package com.softwares.bannari.whatstouch.Utils;

public interface SplitterDelegate {
    void completed();
    void progress(double progress);
    void parts(long parts);
    void started();
}
