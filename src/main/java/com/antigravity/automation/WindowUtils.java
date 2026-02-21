package com.antigravity.automation;

import com.sun.jna.Native;
import com.sun.jna.Structure;
import com.sun.jna.Pointer;
import com.sun.jna.platform.win32.*;
import com.sun.jna.platform.win32.WinDef.HWND;
import com.sun.jna.platform.win32.WinDef.RECT;
import com.sun.jna.ptr.IntByReference;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import java.awt.Rectangle;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;

public class WindowUtils {

    private static final Logger log = LogManager.getLogger(WindowUtils.class);

    // Define the Psapi interface for process information
    public interface Psapi extends com.sun.jna.platform.win32.Psapi {
        Psapi INSTANCE = Native.load("psapi", Psapi.class);

        int GetModuleBaseNameW(WinNT.HANDLE hProcess, com.sun.jna.platform.win32.WinDef.HMODULE hModule,
                char[] lpBaseName, int nSize);
    }



    public static RetUnion findWindowRect(String partialProcessName) {
        // tlh 获取进程号
        Tlhelp32.PROCESSENTRY32.ByReference process =
                new Tlhelp32.PROCESSENTRY32.ByReference();

        WinNT.HANDLE snapshot =
                Kernel32.INSTANCE.CreateToolhelp32Snapshot(
                        Tlhelp32.TH32CS_SNAPPROCESS, null);
        Integer pid = null;
        try {
            while (Kernel32.INSTANCE.Process32Next(snapshot, process)) {
                String exe = Native.toString(process.szExeFile);
                if (exe.toLowerCase().contains(partialProcessName)) {
                    pid = process.th32ProcessID.intValue();
                    Integer finalPid1 = pid;
                    log.info(() -> "Fond Pid " + finalPid1);
                    break;
                }
            }
        } finally {
            Kernel32.INSTANCE.CloseHandle(snapshot);
        }
        // 找不到进程
        if (pid == null) {
            return null;
        }

        final HWND[] targetWindow = { null };

        Integer finalPid = pid;
        User32.INSTANCE.EnumWindows((hWnd, arg1) -> {
            if (!User32.INSTANCE.IsWindowVisible(hWnd)) {
                return true;
            }

            // Get the process ID of the window
            IntByReference processId = new IntByReference();
            User32.INSTANCE.GetWindowThreadProcessId(hWnd, processId);
            if (finalPid.equals(processId.getValue())) {
                targetWindow[0] = hWnd;
                return false; // Stop enumeration
            }
            // Open the process to get its name
            WinNT.HANDLE processHandle = Kernel32.INSTANCE.OpenProcess(
                    Kernel32.PROCESS_QUERY_INFORMATION | Kernel32.PROCESS_VM_READ,
                    false,
                    processId.getValue());

            if (processHandle != null) {
                char[] buffer = new char[1024];
                if (Psapi.INSTANCE.GetModuleBaseNameW(processHandle, null, buffer, 1024) > 0) {
                    String processName = Native.toString(buffer);
                    if (processName.toLowerCase().contains(partialProcessName.toLowerCase())) {
                        targetWindow[0] = hWnd;
                        Kernel32.INSTANCE.CloseHandle(processHandle);
                        return false; // Stop enumeration
                    }
                }
                Kernel32.INSTANCE.CloseHandle(processHandle);
            }
            return true;
        }, null);

        if (targetWindow[0] != null) {
            RECT rect = new RECT();
            User32.INSTANCE.GetWindowRect(targetWindow[0], rect);
            // Handle DPI scaling if necessary, but for now simple rect
            Rectangle rectangle = new Rectangle(rect.left, rect.top, rect.right - rect.left, rect.bottom - rect.top);
            return new RetUnion(rectangle,targetWindow[0]);
        }

        return null; // Window not found
    }

    public static List<String> listVisibleWindows() {
        List<String> windows = new ArrayList<>();
        User32.INSTANCE.EnumWindows(new WinUser.WNDENUMPROC() {
            @Override
            public boolean callback(HWND hWnd, Pointer arg1) {
                if (User32.INSTANCE.IsWindowVisible(hWnd)) {
                    IntByReference processId = new IntByReference();
                    User32.INSTANCE.GetWindowThreadProcessId(hWnd, processId);

                    WinNT.HANDLE processHandle = Kernel32.INSTANCE.OpenProcess(
                            Kernel32.PROCESS_QUERY_INFORMATION | Kernel32.PROCESS_VM_READ,
                            false,
                            processId.getValue());

                    if (processHandle != null) {
                        char[] buffer = new char[1024];
                        if (Psapi.INSTANCE.GetModuleBaseNameW(processHandle, null, buffer, 1024) > 0) {
                            windows.add(Native.toString(buffer));
                        }
                        Kernel32.INSTANCE.CloseHandle(processHandle);
                    }
                }
                return true;
            }
        }, null);
        return windows;
    }
}
