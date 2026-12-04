package org.libreoffice.kit;

import java.nio.ByteBuffer;

public final class DirectBufferAllocator {
    private static final String LOGTAG = "DirectBufferAllocator";

    private DirectBufferAllocator() {
    }

    public static ByteBuffer allocate(int n) {
        if (n <= 0) {
            throw new IllegalArgumentException("Invalid allocation size: " + n);
        }
        ByteBuffer buffer = ByteBuffer.allocateDirect(n);
        if (buffer == null) {
            throw new OutOfMemoryError("allocateDirectBuffer() returned null");
        }
        if (buffer.isDirect()) {
            return buffer;
        }
        throw new AssertionError("allocateDirectBuffer() did not return a direct buffer");
    }

    public static ByteBuffer free(ByteBuffer byteBuffer) {
        if (byteBuffer == null) {
            return null;
        }
        if (!byteBuffer.isDirect()) {
            throw new IllegalArgumentException("ByteBuffer must be direct");
        }
        return null;
    }

    public static ByteBuffer guardedAllocate(int n) {
        try {
            return DirectBufferAllocator.allocate(n);
        } catch (OutOfMemoryError outOfMemoryError) {
            return null;
        }
    }
}
