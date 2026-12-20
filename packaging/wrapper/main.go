//go:build windows
// SPDX-License-Identifier: GPL-3.0-only

// YSL.exe is a tiny Windows shell around YSL.jar. It locates a Java 17+ runtime,
// sets the working directory to the folder containing the exe (so .ysl lands next to it),
// and starts javaw with the jar. It does not contain any launcher logic.
package main

import (
	"fmt"
	"os"
	"os/exec"
	"path/filepath"
	"regexp"
	"strconv"
	"strings"
	"syscall"
	"unsafe"
)

var (
	user32          = syscall.NewLazyDLL("user32.dll")
	messageBoxW     = user32.NewProc("MessageBoxW")
	javaVersionExpr = regexp.MustCompile(`version "([0-9]+)(?:\.([0-9]+))?`)
)

func main() {
	if err := run(); err != nil {
		showError("YSL 启动失败", err.Error())
		os.Exit(1)
	}
}

func run() error {
	exe, err := os.Executable()
	if err != nil {
		return fmt.Errorf("无法确定 YSL.exe 的位置：%v", err)
	}
	exeDir := filepath.Dir(exe)
	jarPath := filepath.Join(exeDir, "YSL.jar")
	if info, statErr := os.Stat(jarPath); statErr != nil || info.IsDir() {
		return fmt.Errorf("找不到 YSL.jar。\n\n请确认 YSL.exe 与 YSL.jar 放在同一个文件夹中。\n预期路径：%s", jarPath)
	}

	javaExe, err := findJava()
	if err != nil {
		return err
	}
	if err := checkJavaVersion(javaExe); err != nil {
		return err
	}

	args := append([]string{"-Dfile.encoding=UTF-8", "-jar", jarPath}, os.Args[1:]...)
	cmd := exec.Command(javaExe, args...)
	cmd.Dir = exeDir
	cmd.Stdout = nil
	cmd.Stderr = nil
	cmd.Stdin = nil
	if err := cmd.Start(); err != nil {
		return fmt.Errorf("无法启动 Java：%v\n\n请确认已安装 Java 17 或更高版本，并设置 JAVA_HOME 或把 java 加入 PATH。", err)
	}
	// Do not wait for YSL; the launcher should stay open after the exe returns.
	return nil
}

// findJava prefers javaw.exe (no console window) and falls back to javaw/java on PATH.
func findJava() (string, error) {
	var candidates []string
	if forced := os.Getenv("YSL_JAVA"); forced != "" {
		candidates = append(candidates, forced)
	}
	if javaHome := os.Getenv("JAVA_HOME"); javaHome != "" {
		candidates = append(candidates,
			filepath.Join(javaHome, "bin", "javaw.exe"),
			filepath.Join(javaHome, "bin", "java.exe"))
	}
	for _, name := range []string{"javaw.exe", "java.exe", "javaw", "java"} {
		if found, err := exec.LookPath(name); err == nil {
			candidates = append(candidates, found)
		}
	}
	candidates = append(candidates, globJavaExecutables()...)
	if info, err := os.Stat(`C:\Program Files\Android\Android Studio\jbr\bin\javaw.exe`); err == nil && !info.IsDir() {
		candidates = append(candidates, `C:\Program Files\Android\Android Studio\jbr\bin\javaw.exe`)
	}

	for _, candidate := range candidates {
		if candidate == "" {
			continue
		}
		info, err := os.Stat(candidate)
		if err == nil && !info.IsDir() {
			return candidate, nil
		}
	}
	return "", fmt.Errorf("没有找到 Java 17 或更高版本。\n\n请安装 JDK/JRE 17+（例如 Eclipse Temurin / Adoptium），并设置 JAVA_HOME，或把 java 加入 PATH。\n\nYSL 只是一个 jar，exe 只是启动它的外壳。")
}

func globJavaExecutables() []string {
	var patterns []string
	for _, env := range []string{"ProgramFiles", "ProgramFiles(x86)"} {
		if root := os.Getenv(env); root != "" {
			for _, vendor := range []string{
				`Java\*\bin\javaw.exe`,
				`Eclipse Adoptium\*\bin\javaw.exe`,
				`AdoptOpenJDK\*\bin\javaw.exe`,
				`Microsoft\jdk-*\bin\javaw.exe`,
				`Zulu\*\bin\javaw.exe`,
				`BellSoft\*\bin\javaw.exe`,
				`Amazon Corretto\*\bin\javaw.exe`,
			} {
				patterns = append(patterns, filepath.Join(root, vendor))
			}
		}
	}
	if local := os.Getenv("LOCALAPPDATA"); local != "" {
		patterns = append(patterns,
			filepath.Join(local, `Programs\Eclipse Adoptium\*\bin\javaw.exe`),
			filepath.Join(local, `Programs\IntelliJ IDEA*\jbr\bin\javaw.exe`))
	}
	var results []string
	for _, pattern := range patterns {
		matches, _ := filepath.Glob(pattern)
		results = append(results, matches...)
	}
	return results
}

func checkJavaVersion(javaExe string) error {
	javaConsole := javaExe
	if strings.EqualFold(filepath.Base(javaExe), "javaw.exe") {
		javaConsole = filepath.Join(filepath.Dir(javaExe), "java.exe")
	}
	if _, err := os.Stat(javaConsole); err != nil {
		return nil // cannot probe; let the JVM report its own error
	}
	cmd := exec.Command(javaConsole, "-version")
	cmd.SysProcAttr = &syscall.SysProcAttr{HideWindow: true}
	output, err := cmd.CombinedOutput()
	if err != nil {
		return nil
	}
	match := javaVersionExpr.FindStringSubmatch(string(output))
	if len(match) < 2 {
		return nil
	}
	major, _ := strconv.Atoi(match[1])
	if major == 1 && len(match) > 2 {
		// Java 8 style: 1.8.0_xxx -> 8. We only support 17+.
		minor, _ := strconv.Atoi(match[2])
		major = minor
	}
	if major > 0 && major < 17 {
		return fmt.Errorf("当前找到的 Java 版本过旧（需要 Java 17 或更高版本）。\n\n使用的 Java：%s\n请安装 JDK/JRE 17+ 并设置 JAVA_HOME，或调整 PATH。", javaExe)
	}
	return nil
}

func showError(title, text string) {
	titlePtr, _ := syscall.UTF16PtrFromString(title)
	textPtr, _ := syscall.UTF16PtrFromString(text)
	messageBoxW.Call(0,
		uintptr(unsafe.Pointer(textPtr)),
		uintptr(unsafe.Pointer(titlePtr)),
		0x10) // MB_ICONERROR
}

