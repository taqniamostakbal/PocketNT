package com.pocketnt.app;

import android.graphics.Bitmap;
import android.graphics.Rect;
import android.net.LocalSocket;
import android.net.LocalSocketAddress;
import android.system.ErrnoException;
import android.system.Os;
import android.util.Log;

import java.io.ByteArrayOutputStream;
import java.io.FileDescriptor;
import java.io.FileInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.Buffer;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.IntBuffer;
import java.nio.channels.FileChannel;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * The app's end of the session host's socket (kernel/src/win32k/host.cpp describes the
 * protocol): the frame is shared memory the host composes into, told apart by dirty
 * rectangles; input, clipboard text and programs to start go back as lines.
 */
final class Link {
    /** What the host says; all of it on the link's thread. */
    interface Listener {
        /** A part of the frame changed, or the frame is new. */
        default void onFrame(Bitmap frame) { }

        /** Where the caret is, and the window it is in; empty when there is none. */
        default void onCaret(Rect caret, Rect window) { }

        /** Whether a finger that moves drags what is at this place, or scrolls. */
        default void onTouchKind(boolean drags, int x, int y) { }

        /** The pointer's shape, one of Windows' IDC_ numbers. */
        default void onPointerShape(int shape) { }

        /** Where the pointer is now, in Windows pixels; buttons: 1 left, 2 right, 4 middle. */
        default void onCursor(int x, int y, int buttons) { }

        /** Where a mouse can go, in Windows pixels: a program may keep it in. */
        default void onCursorClip(Rect clip) { }

        /** A view's window was closed, or minimized. */
        default void onWindowGone() { }

        default void onWindowMinimized() { }

        // For the desktop's link only.

        default void onImage(String line) { }

        default void onClipboard(String text) { }

        /** A window is new, or has another title or state. */
        default void onWindow(long hwnd, boolean minimized, String program, String title) { }

        default void onWindowEnded(long hwnd) { }

        /** This window is in front now, 0 if none is; it may be one that has a view. */
        default void onFront(long hwnd, boolean hasView) { }

        default void onIcon(long hwnd, Bitmap icon) { }

        /** The shell is there: Start and the taskbar. */
        default void onShell() { }

        /** A program records sound. */
        default void onRecording() { }

        /** A program needs the screen to stay on, as for a video, or no more. */
        default void onStayAwake(boolean on) { }

        /** The user wants the app's menu, or a file, or a web address, opened or shared by an app. */
        default void onHandOver(String verb, String what) { }

        /** Windows was shut down, or is to start again. */
        default void onEnded(boolean restart) { }

        /** The session closed the connection without saying so. */
        default void onLost() { }
    }

    private final String name;
    private final Listener listener;
    private final long window;  // the one it shows alone, 0: the desktop
    private int width, height;  // of the display, 0 while nobody sees it
    // Lines go out in order on one thread, so a drag never overtakes the tap before it.
    private final ExecutorService out = Executors.newSingleThreadExecutor();
    private volatile boolean open = true;
    private volatile boolean ended;
    private volatile LocalSocket socket;
    private final Object connected = new Object();

    private IntBuffer shared;
    private volatile Bitmap frame;
    private int stride;
    private int[] row = new int[0];

    Link(String name, long window, int width, int height, Listener listener) {
        this.name = name;
        this.window = window;
        this.width = width;
        this.height = height;
        this.listener = listener;
        new Thread(this::run, "pocketnt-link").start();
    }

    /** The display has another size now; 0, 0 when nobody sees it. */
    void size(int w, int h) {
        synchronized (this) {
            if (w == width && h == height) return;
            width = w;
            height = h;
        }
        send(hello());
    }

    private synchronized String hello() {
        return (window == 0 ? "z " : "v " + window + " ") + width + " " + height;
    }

    /** Windows was shut down, and said so. */
    boolean ended() {
        return ended;
    }

    /** What the display shows, null before there is anything. */
    Bitmap frame() {
        return frame;
    }

    void close() {
        open = false;
        LocalSocket s = socket;
        try {
            if (s != null) s.close();
        } catch (IOException ignored) {
        }
        synchronized (connected) {
            connected.notifyAll();
        }
        out.shutdownNow();
    }

    private void run() {
        while (open) {
            LocalSocket s = new LocalSocket(LocalSocket.SOCKET_STREAM);
            try {
                s.connect(new LocalSocketAddress(name, LocalSocketAddress.Namespace.ABSTRACT));
                s.getOutputStream().write((hello() + "\n").getBytes(StandardCharsets.UTF_8));
                synchronized (connected) {
                    socket = s;
                    connected.notifyAll();
                }
                read(s);
            } catch (IOException | RuntimeException e) {
                if (socket != null) Log.i(Kernel.TAG, "link: " + e);
            }
            boolean lost = socket != null && open && !ended;
            socket = null;
            if (lost) listener.onLost();
            try {
                s.close();
                Thread.sleep(50);  // the host is still starting, or has just ended
            } catch (IOException | InterruptedException ignored) {
            }
        }
    }

    private void read(LocalSocket s) throws IOException {
        InputStream in = s.getInputStream();
        ByteArrayOutputStream line = new ByteArrayOutputStream();
        byte[] buf = new byte[8192];
        FileDescriptor fd = null;
        for (int n; open && (n = in.read(buf)) > 0; ) {
            FileDescriptor[] got = s.getAncillaryFileDescriptors();
            if (got != null && got.length > 0) fd = got[0];
            for (int i = 0; i < n; i++) {
                if (buf[i] != '\n') {
                    line.write(buf[i]);
                    continue;
                }
                String text = line.toString(StandardCharsets.UTF_8.name());
                line.reset();
                if (text.startsWith("f ")) {
                    map(text, fd);
                    fd = null;
                } else {
                    take(text);
                }
            }
        }
    }

    private static int[] numbers(String line) {
        String[] f = line.substring(2).split(" ");
        int[] v = new int[f.length];
        for (int i = 0; i < f.length; i++) v[i] = Integer.parseInt(f[i]);
        return v;
    }

    private void map(String line, FileDescriptor fd) throws IOException {
        if (fd == null) throw new IOException("no frame descriptor");
        int[] v = numbers(line);  // width, height, bytes a row, where the pixels start
        try (FileInputStream f = new FileInputStream(fd)) {
            Buffer all = f.getChannel().map(FileChannel.MapMode.READ_ONLY, 0, v[3] + (long) v[2] * v[1]);
            all.position(v[3]);
            shared = ((ByteBuffer) all).slice().order(ByteOrder.LITTLE_ENDIAN).asIntBuffer();
        } finally {
            try {
                Os.close(fd);
            } catch (ErrnoException ignored) {
            }
        }
        stride = v[2] / 4;
        // What is in the memory can be of another size still. All of it is drawn next, and shown then.
        Bitmap b = Bitmap.createBitmap(v[0], v[1], Bitmap.Config.ARGB_8888);
        b.setHasAlpha(false);
        frame = b;
    }

    private void take(String line) {
        if (line.equals("e")) listener.onWindowGone();
        if (line.equals("m")) listener.onWindowMinimized();
        if (line.length() < 2) return;
        switch (line.charAt(0)) {
            case 'd': {
                int[] v = numbers(line);
                copy(v[0], v[1], v[2], v[3]);
                break;
            }
            case 'i': {
                int[] v = numbers(line);
                listener.onCaret(new Rect(v[0], v[1], v[0] + v[2], v[1] + v[3]),
                        new Rect(v[4], v[5], v[4] + v[6], v[5] + v[7]));
                break;
            }
            case 'g': {
                int[] v = numbers(line);
                listener.onTouchKind(v[0] == 2, v[1], v[2]);
                break;
            }
            case 'q':
                listener.onPointerShape(numbers(line)[0]);
                break;
            case 'c': {
                int[] v = numbers(line);
                listener.onCursor(v[0], v[1], v[2]);
                break;
            }
            case 'k': {
                int[] v = numbers(line);
                listener.onCursorClip(new Rect(v[0], v[1], v[2], v[3]));
                break;
            }
            case 'l': {
                String[] f = line.split("\t", 3);
                int[] v = numbers(f[0]);
                listener.onWindow(v[0], v[1] != 0, f[1], f[2]);
                break;
            }
            case '-':
                listener.onWindowEnded(numbers(line)[0]);
                break;
            case 'w':
            case 'u':
                listener.onFront(numbers(line)[0], line.charAt(0) == 'u');
                break;
            case 'o': {
                String[] f = line.split(" ");
                int size = Integer.parseInt(f[2]);
                int[] px = new int[size * size];
                for (int i = 0; i < px.length; i++) px[i] = Integer.parseUnsignedInt(f[3].substring(i * 8, i * 8 + 8), 16);
                listener.onIcon(Long.parseLong(f[1]), Bitmap.createBitmap(px, size, size, Bitmap.Config.ARGB_8888));
                break;
            }
            case 'a':
                listener.onRecording();
                break;
            case 'y':
                listener.onStayAwake(numbers(line)[0] != 0);
                break;
            case 'h':
                listener.onShell();
                break;
            case 's': {
                int space = line.indexOf(' ', 2);
                if (space > 0) listener.onHandOver(line.substring(2, space), line.substring(space + 1));
                break;
            }
            case 'x':
                ended = true;
                listener.onEnded(numbers(line)[0] != 0);
                break;
            case 'I':
                listener.onImage(line);
                break;
            case 'p':
                listener.onClipboard(unescape(line.substring(2)));
                break;
            default:
        }
    }

    /** Copies a part of the shared frame into the bitmap. The view draws under the same lock. */
    private void copy(int x, int y, int w, int h) {
        if (shared == null || frame == null || w <= 0 || h <= 0) return;
        // Not copyPixelsFromBuffer: Windows has blue in the lowest byte, a bitmap red, and setPixels swaps them. The highest
        // byte may be anything, since the bitmap has no alpha.
        int needed = w * h;
        if (row.length < needed) row = new int[needed];
        for (int j = 0; j < h; j++) {
            shared.position((y + j) * stride + x);
            shared.get(row, j * w, w);
        }
        synchronized (frame) {
            frame.setPixels(row, 0, w, x, y, w, h);
        }
        listener.onFrame(frame);
    }

    void pointer(int x, int y, int buttons) {
        send("m " + x + " " + y + " " + buttons);
    }

    /** A mouse that says how far it went, which is more than the pointer does at the edge of the screen. */
    void pointer(int x, int y, int buttons, int dx, int dy) {
        send("m " + x + " " + y + " " + buttons + " " + dx + " " + dy);
    }

    void click(int x, int y, int button) {
        pointer(x, y, 0);
        pointer(x, y, button);
        pointer(x, y, 0);
    }

    void wheel(int delta) {
        send("w " + delta);
    }

    /** The wheel sideways; positive is to the right. */
    void wheelSideways(int delta) {
        send("h " + delta);
    }

    /** The user is here now. */
    void focus() {
        send("f");
    }

    void askForIcon(long hwnd) {
        send("o " + hwnd);
    }

    void closeWindow(long hwnd) {
        send("x " + hwnd);
    }

    void key(int vk, boolean down) {
        send("k " + vk + " " + (down ? 1 : 0));
    }

    /** A key of a keyboard, and what it types there: Windows may have another layout. */
    void key(int vk, boolean down, int types) {
        send("k " + vk + " " + (down ? 1 : 0) + (types != 0 ? " " + types : ""));
    }

    void press(int vk) {
        key(vk, true);
        key(vk, false);
    }

    void text(String s) {
        send("t " + s.replace("\n", ""));
    }

    void battery(int state) {
        send("B " + state);
    }

    void image(String line) {
        send(line);
    }

    void clipboard(String s) {
        send("p " + s.replace("\\", "\\\\").replace("\r", "").replace("\n", "\\n"));
    }

    /** Starts another program on the same desktop. */
    void start(String program) {
        send("r\t" + program);
    }

    private static String unescape(String s) {
        StringBuilder b = new StringBuilder(s.length());
        for (int i = 0; i < s.length(); i++) {
            char c = s.charAt(i);
            if (c == '\\' && i + 1 < s.length()) c = s.charAt(++i) == 'n' ? '\n' : s.charAt(i);
            b.append(c);
        }
        return b.toString();
    }

    private void send(String line) {
        if (!open) return;
        out.execute(() -> {
            try {
                synchronized (connected) {
                    while (open && socket == null) connected.wait();
                }
                LocalSocket s = socket;
                if (s == null) return;
                OutputStream o = s.getOutputStream();
                o.write((line + "\n").getBytes(StandardCharsets.UTF_8));
            } catch (IOException e) {
                Log.i(Kernel.TAG, "link: " + e);
            } catch (InterruptedException ignored) {
            }
        });
    }

    static String readAll(InputStream in) throws IOException {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        byte[] b = new byte[4096];
        int r;
        while ((r = in.read(b)) > 0) out.write(b, 0, r);
        return out.toString(StandardCharsets.UTF_8.name());
    }
}
