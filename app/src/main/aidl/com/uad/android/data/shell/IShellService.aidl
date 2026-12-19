package com.uad.android.data.shell;

interface IShellService {
    String exec(String command);
    void destroy();
}
