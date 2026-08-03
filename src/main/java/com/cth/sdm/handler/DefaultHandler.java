package com.cth.sdm.handler;

import org.springframework.stereotype.Component;

import java.io.File;

@Component
public class DefaultHandler implements DocumentHandler {

    @Override
    public boolean supports(String filename) {
        // Fallback for everything else
        return true;
    }

    @Override
    public String process(File file) throws Exception {
        long bytes = file.length();
        return "Processed general document of size " + bytes + " bytes as raw binary/text.";
    }
}
