package com.antigravity.automation;

import com.sun.jna.platform.win32.WinDef;
import lombok.Getter;
import lombok.Setter;

import java.awt.*;

@Setter
@Getter
public final class RetUnion {

    private Rectangle rectangle;
    private WinDef.HWND hwnd;

    public RetUnion(Rectangle rectangle, WinDef.HWND hwnd) {
        this.rectangle = rectangle;
        this.hwnd = hwnd;
    }

}
