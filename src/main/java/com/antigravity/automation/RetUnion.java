package com.antigravity.automation;

import com.sun.jna.platform.win32.WinDef;

import java.awt.*;

public class RetUnion {

    private Rectangle rectangle;
    private WinDef.HWND hwnd;

    public RetUnion(Rectangle rectangle, WinDef.HWND hwnd) {
        this.rectangle = rectangle;
        this.hwnd = hwnd;
    }

    public Rectangle getRectangle() {
        return rectangle;
    }

    public void setRectangle(Rectangle rectangle) {
        this.rectangle = rectangle;
    }

    public WinDef.HWND getHwnd() {
        return hwnd;
    }

    public void setHwnd(WinDef.HWND hwnd) {
        this.hwnd = hwnd;
    }
}
