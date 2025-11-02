package com.gmail.bobason01.questmanager.util;

import com.gmail.bobason01.questmanager.QuestManagerPlugin;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.text.SimpleDateFormat;
import java.util.*;
import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicBoolean;

public final class LogManager {
    private final QuestManagerPlugin plugin;
    private final BlockingQueue<String> queue = new LinkedBlockingQueue<>(4096);
    private final AtomicBoolean running = new AtomicBoolean(false);
    private Thread writerThread;
    private File logFile;
    private PrintWriter writer;
    private final SimpleDateFormat dateFmt = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.ROOT);
    private final SimpleDateFormat fileFmt = new SimpleDateFormat("yyyy-MM-dd", Locale.ROOT);

    public LogManager(QuestManagerPlugin plugin) {
        this.plugin = plugin;
        prepareLogFile();
    }

    private void prepareLogFile() {
        try {
            File dir = new File(plugin.getDataFolder(), "logs");
            if (!dir.exists()) dir.mkdirs();
            String today = fileFmt.format(new Date());
            logFile = new File(dir, today + ".log");
            writer = new PrintWriter(new OutputStreamWriter(new FileOutputStream(logFile, true), StandardCharsets.UTF_8), true);
        } catch (IOException e) {
            e.printStackTrace();
        }
    }

    public void start() {
        if (running.getAndSet(true)) return;
        writerThread = new Thread(() -> {
            List<String> buffer = new ArrayList<>(128);
            long lastFlush = System.currentTimeMillis();
            while (running.get()) {
                try {
                    String line = queue.poll(100, TimeUnit.MILLISECONDS);
                    if (line != null) buffer.add(line);
                    long now = System.currentTimeMillis();
                    if (!buffer.isEmpty() && (buffer.size() >= 50 || now - lastFlush > 2000)) {
                        flush(buffer);
                        buffer.clear();
                        lastFlush = now;
                    }
                } catch (Throwable t) {
                    t.printStackTrace();
                }
            }
            // flush on shutdown
            if (!queue.isEmpty()) flush(new ArrayList<>(queue));
            closeWriter();
        }, "QuestManager-Logger");
        writerThread.setDaemon(true);
        writerThread.start();
    }

    public void log(String msg) {
        if (!running.get()) return;
        String time = dateFmt.format(new Date());
        queue.offer("[" + time + "] " + msg);
    }

    public void error(Throwable t) {
        if (t == null) return;
        StringWriter sw = new StringWriter();
        t.printStackTrace(new PrintWriter(sw));
        log("ERROR: " + sw);
    }

    private synchronized void flush(Collection<String> lines) {
        try {
            for (String s : lines) writer.println(s);
            writer.flush();
        } catch (Throwable t) {
            t.printStackTrace();
        }
    }

    private void closeWriter() {
        try {
            if (writer != null) writer.close();
        } catch (Throwable ignored) {}
    }

    public void stop() {
        running.set(false);
        if (writerThread != null) {
            try {
                writerThread.join(500);
            } catch (InterruptedException ignored) {}
        }
        closeWriter();
    }

    public File getCurrentFile() {
        return logFile;
    }
}
