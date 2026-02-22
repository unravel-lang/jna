package com.antigravity.automation;

import com.sun.jna.Pointer;
import com.sun.jna.platform.win32.User32;
import com.sun.jna.platform.win32.WinDef;
import com.sun.jna.platform.win32.WinUser;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import java.awt.AWTException;
import java.awt.Rectangle;
import java.awt.Robot;
import java.awt.event.InputEvent;
import java.awt.image.BufferedImage;

public class BotUtils {

    public static final WinDef.HWND HWND_TOPMOST = new WinDef.HWND(Pointer.createConstant(-1));
    private static final Logger log = LogManager.getLogger(BotUtils.class);
    private Robot robot;

    public BotUtils() throws AWTException {
        this.robot = new Robot();
    }

    public void click(int x, int y) {
        robot.mouseMove(x, y);
        robot.mousePress(InputEvent.BUTTON1_DOWN_MASK);
        robot.delay(100);
        robot.mouseRelease(InputEvent.BUTTON1_DOWN_MASK);
    }

    public void mouseWheel(Rectangle windowRect,int amt,boolean needMove) {
        if (needMove) {
            robot.mouseMove((int) windowRect.getCenterX(), (int) windowRect.getCenterY());
        }
        log.info("滚轮移动");
        robot.mouseWheel(amt);
    }

    public BufferedImage captureScreen(RetUnion screenRect) {
        return captureScreen(screenRect, true);
    }

    public BufferedImage captureScreen(RetUnion screenRect, boolean forceTop) {
        Rectangle rectangle = screenRect.getRectangle();
        if (rectangle == null) {
            return null;
        }
        if (forceTop) {
            // 截图前窗口置顶
            WinDef.HWND hwnd = screenRect.getHwnd();
            User32.INSTANCE.ShowWindow(hwnd, WinUser.SW_RESTORE);
            User32.INSTANCE.SetForegroundWindow(hwnd);
            User32.INSTANCE.SetWindowPos(
                    hwnd,
                    HWND_TOPMOST,
                    0, 0, 0, 0,
                    WinUser.SWP_NOMOVE | WinUser.SWP_NOSIZE);
            this.delay(200);
        }
        this.delay(200);
        return robot.createScreenCapture(rectangle);
    }

    public void delay(int ms) {
        robot.delay(ms);
    }
}
