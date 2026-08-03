package com.cth.sdm.handler;

import org.apache.poi.xslf.usermodel.XMLSlideShow;
import org.springframework.stereotype.Component;

import java.io.File;
import java.io.FileInputStream;

@Component
public class PptxHandler implements DocumentHandler {

    @Override
    public boolean supports(String filename) {
        return filename.toLowerCase().endsWith(".pptx");
    }

    @Override
    public String process(File file) throws Exception {
        try (FileInputStream fis = new FileInputStream(file);
             XMLSlideShow slideShow = new XMLSlideShow(fis)) {
            int slideCount = slideShow.getSlides().size();
            return "Processed PowerPoint presentation. Found " + slideCount + " slides.";
        }
    }
}
