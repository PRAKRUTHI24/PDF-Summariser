package com.example.demo.config;

import net.sourceforge.tess4j.Tesseract;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class TesseractConfig {

    @Bean // This method creates the bean that Spring will manage
    public Tesseract tesseract() {
        Tesseract tesseract = new Tesseract();
        
        // --- CRITICAL CONFIGURATION ---
        // 1. Set the language(s) to recognize (e.g., English)
        tesseract.setLanguage("eng");
        
        // 2. Set the path to the TESSDATA directory. 
        //    Tess4J needs the language files (e.g., 'eng.traineddata').
        //    If Tesseract is installed globally or Tess4J is set up to download, this might not be needed.
        //    If you encounter "Error opening data file...", uncomment and set this path.
        tesseract.setDatapath("/opt/homebrew/share/tessdata");

        // For processing PDFs, sometimes setting the page segmentation mode (PSM) helps:
        tesseract.setPageSegMode(1); // 1 is for automatic page segmentation with OSD (Orientation and Script Detection)

        return tesseract;
    }
}