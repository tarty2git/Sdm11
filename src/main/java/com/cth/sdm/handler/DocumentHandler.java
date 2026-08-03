package com.cth.sdm.handler;

import java.io.File;

public interface DocumentHandler {
    boolean supports(String filename);
    String process(File file) throws Exception;
}
