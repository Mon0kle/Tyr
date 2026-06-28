package com.monokle.tyr;

import java.io.BufferedReader;
import java.io.DataOutputStream;
import java.io.IOException;
import java.io.InputStreamReader;

public class RootShell {
    private Process suProcess;
    private DataOutputStream os;
    private BufferedReader stdout;
    private BufferedReader stderr;

    public boolean start() {
        try {
            suProcess = Runtime.getRuntime().exec("su");
            os = new DataOutputStream(suProcess.getOutputStream());
            stdout = new BufferedReader(new InputStreamReader(suProcess.getInputStream()));
            stderr = new BufferedReader(new InputStreamReader(suProcess.getErrorStream()));
            return true;
        } catch (IOException e) {
            e.printStackTrace();
            return false;
        }
    }

    public String runCommand(String command) {
        StringBuilder err = new StringBuilder();
        String marker = "----CMD_DONE_MARKER----";

        try {
            os.writeBytes(command + "\n");
            os.writeBytes("echo " + marker + " 1>&2\n"); // redirect marker to stderr
            os.flush();

            String line;
            while ((line = stderr.readLine()) != null) {
                if (line.contains(marker)) break;
                err.append(line).append("\n");
            }

        } catch (IOException e) {
            e.printStackTrace();
            err.append("IOException: ").append(e.getMessage()).append("\n");
        }

        return err.toString();
    }

    public void stop() {
        try {
            os.writeBytes("exit\n");
            os.flush();
            suProcess.waitFor();
        } catch (IOException | InterruptedException e) {
            e.printStackTrace();
        }
    }
}