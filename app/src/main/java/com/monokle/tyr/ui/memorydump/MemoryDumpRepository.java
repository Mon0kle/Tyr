package com.monokle.tyr.ui.memorydump;

import com.monokle.tyr.ui.log.BaseLogRepository;

public class MemoryDumpRepository extends BaseLogRepository {

    private static MemoryDumpRepository instance;
    private volatile boolean isDumping = false;

    public static synchronized MemoryDumpRepository getInstance() {
        if (instance == null) instance = new MemoryDumpRepository();
        return instance;
    }

    public boolean isDumping() {
        return isDumping;
    }

    public void setDumping(boolean dumping) {
        isDumping = dumping;
    }
}
