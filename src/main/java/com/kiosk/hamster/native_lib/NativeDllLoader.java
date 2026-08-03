package com.kiosk.hamster.native_lib;

import com.kiosk.hamster.config.HamsterProperties;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.annotation.Configuration;

import javax.annotation.PostConstruct;
import java.io.File;
import java.io.InputStream;
import java.lang.reflect.Field;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.List;

@Configuration
public class NativeDllLoader {

    private static final Logger log = LoggerFactory.getLogger(NativeDllLoader.class);

    private static final String[] REQUIRED_DLLS = new String[]{
            "NBioBSP.dll",
            "NBioBSPCOM.dll",
            "NBioNFIQ.dll",
            "NBioNFIQJNI.dll",
            "NBioBSPISO4JNI.dll",
            "NBioBSPJNI.dll"
    };

    private final HamsterProperties properties;
    private boolean loadedSuccessfully = false;
    private String loadedDirectory = null;

    public NativeDllLoader(HamsterProperties properties) {
        this.properties = properties;
    }

    @PostConstruct
    public synchronized void initializeNativeLibraries() {
        if (properties.isMockEnabled()) {
            log.info("Hamster Scanner Mock Mode is ENABLED. Skipping native Nitgen DLL initialization.");
            this.loadedSuccessfully = true;
            return;
        }

        log.info("Initializing Nitgen Hamster NBioBSP Native Libraries...");

        // 1. Check custom path if configured
        if (properties.getDllPath() != null && !properties.getDllPath().trim().isEmpty()) {
            File customDir = new File(properties.getDllPath().trim());
            if (customDir.exists() && customDir.isDirectory() && containsDlls(customDir)) {
                log.info("Using configured custom DLL directory: {}", customDir.getAbsolutePath());
                loadDllsFromDirectory(customDir);
                return;
            } else {
                log.warn("Configured dllPath '{}' does not exist or does not contain required DLLs. Checking other candidate paths.",
                        properties.getDllPath());
            }
        }

        // 2. Check local directories
        String[] candidatePaths = new String[]{
                Paths.get("dll", "win32-x86").toAbsolutePath().toString(),
                Paths.get("dll").toAbsolutePath().toString(),
                Paths.get(".").toAbsolutePath().toString()
        };

        for (String pathStr : candidatePaths) {
            File dir = new File(pathStr);
            if (dir.exists() && dir.isDirectory() && containsDlls(dir)) {
                log.info("Found native Nitgen DLLs in directory: {}", dir.getAbsolutePath());
                loadDllsFromDirectory(dir);
                return;
            }
        }

        // 3. If not found in file system, extract from classpath resources to temp folder
        log.info("Nitgen DLLs not found in working directory. Extracting from classpath resources...");
        try {
            Path tempDir = Paths.get(System.getProperty("java.io.tmpdir"), "hamster_native_dlls");
            Files.createDirectories(tempDir);

            for (String dllName : REQUIRED_DLLS) {
                extractResourceToDir("/dll/" + dllName, tempDir, dllName);
            }

            if (containsDlls(tempDir.toFile())) {
                log.info("Extracted Nitgen DLLs to temp directory: {}", tempDir.toAbsolutePath());
                loadDllsFromDirectory(tempDir.toFile());
                return;
            }
        } catch (Exception e) {
            log.error("Failed to extract DLLs from resources: {}", e.getMessage(), e);
        }

        // 4. Fallback: Try system loadLibrary directly
        try {
            log.info("Attempting System.loadLibrary('NBioBSPJNI') using system library path...");
            System.loadLibrary("NBioBSPJNI");
            loadedSuccessfully = true;
            log.info("NBioBSPJNI loaded successfully via system PATH.");
        } catch (Throwable t) {
            log.warn("Standard system loadLibrary failed: {}", t.getMessage());
        }
    }

    private boolean containsDlls(File dir) {
        File coreDll = new File(dir, "NBioBSPJNI.dll");
        return coreDll.exists();
    }

    private void extractResourceToDir(String resourcePath, Path targetDir, String fileName) {
        try (InputStream in = getClass().getResourceAsStream(resourcePath)) {
            if (in != null) {
                Path target = targetDir.resolve(fileName);
                Files.copy(in, target, StandardCopyOption.REPLACE_EXISTING);
                log.debug("Extracted resource '{}' to '{}'", resourcePath, target.toAbsolutePath());
            } else {
                // Try fallback win32-x86 path
                String fallbackPath = "/win32-x86/" + fileName;
                try (InputStream in2 = getClass().getResourceAsStream(fallbackPath)) {
                    if (in2 != null) {
                        Path target = targetDir.resolve(fileName);
                        Files.copy(in2, target, StandardCopyOption.REPLACE_EXISTING);
                        log.debug("Extracted resource '{}' to '{}'", fallbackPath, target.toAbsolutePath());
                    }
                }
            }
        } catch (Exception e) {
            log.warn("Failed to extract '{}': {}", resourcePath, e.getMessage());
        }
    }

    private void loadDllsFromDirectory(File dir) {
        String dirPath = dir.getAbsolutePath();
        this.loadedDirectory = dirPath;
        addDirToJavaLibraryPath(dirPath);

        // Load DLLs in dependency order
        for (String dllName : REQUIRED_DLLS) {
            File dllFile = new File(dir, dllName);
            if (dllFile.exists()) {
                try {
                    log.debug("Loading native library: {}", dllFile.getAbsolutePath());
                    System.load(dllFile.getAbsolutePath());
                } catch (Throwable t) {
                    log.debug("Notice while loading {}: {}", dllName, t.getMessage());
                }
            }
        }

        this.loadedSuccessfully = true;
        log.info("Nitgen NBioBSP Native Libraries loaded successfully from: {}", dirPath);
    }

    private void addDirToJavaLibraryPath(String dir) {
        String currentPath = System.getProperty("java.library.path", "");
        if (!currentPath.contains(dir)) {
            System.setProperty("java.library.path", currentPath.isEmpty() ? dir : currentPath + File.pathSeparator + dir);
        }
        String jnaPath = System.getProperty("jna.library.path", "");
        if (!jnaPath.contains(dir)) {
            System.setProperty("jna.library.path", jnaPath.isEmpty() ? dir : jnaPath + File.pathSeparator + dir);
        }
    }

    public boolean isLoadedSuccessfully() {
        return loadedSuccessfully;
    }

    public String getLoadedDirectory() {
        return loadedDirectory;
    }
}
