package org.libreoffice.kit;

import java.nio.ByteBuffer;

public class Office {
    private ByteBuffer handle;
    private MessageCallback messageCallback = null;

    public Office(ByteBuffer byteBuffer) {
        this.handle = byteBuffer;
        this.bindMessageCallback();
    }

    private native void bindMessageCallback();

    private native ByteBuffer documentLoadNative(String path);

    private void messageRetrievedLOKit(int n, String string) {
        MessageCallback callback = this.messageCallback;
        if (callback != null) {
            callback.messageRetrieved(n, string);
        }
    }

    public native void destroy();

    public native void destroyAndExit();

    public Document documentLoad(String path) {
        ByteBuffer docHandle = this.documentLoadNative(path);
        if (docHandle != null) {
            return new Document(docHandle);
        }
        return null;
    }

    public native String getError();

    public native void setDocumentPassword(String url, String password);

    public void setMessageCallback(MessageCallback messageCallback) {
        this.messageCallback = messageCallback;
    }

    public native void setOptionalFeatures(long features);

    public interface MessageCallback {
        void messageRetrieved(int n, String string);
    }
}
