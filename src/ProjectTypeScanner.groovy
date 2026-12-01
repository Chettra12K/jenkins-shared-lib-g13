import groovy.json.JsonSlurper
import java.nio.file.Files
import java.nio.file.Path
import java.nio.file.Paths

class ProjectTypeScanner {

    static class ScanResult {
        String framework = "Unknown"
        String buildTool = "Unknown"
        String language = "Unknown"

        @Override
        String toString() {
            return "Framework: ${framework} | Build Tool: ${buildTool} | Language: ${language}"
        }
    }

    ScanResult scan(String directoryPath) {
        Path root = Paths.get(directoryPath)
        if (!Files.exists(root) || !Files.isDirectory(root)) {
            throw new IllegalArgumentException("Invalid directory path: ${directoryPath}")
        }

        ScanResult result = new ScanResult()

        // 1. Check Node.js / Frontend Projects
        Path packageJson = root.resolve("package.json")
        if (Files.exists(packageJson)) {
            result.language = "JavaScript/TypeScript"
            result.buildTool = detectNodePackageManager(root)
            result.framework = detectNodeFramework(packageJson)
            return result
        }

        // 2. Check JVM / Spring Projects (Maven)
        Path pomXml = root.resolve("pom.xml")
        if (Files.exists(pomXml)) {
            result.language = "Java/Kotlin/Groovy"
            result.buildTool = "Maven"
            result.framework = detectSpringInFile(pomXml) ? "Spring Boot / Spring" : "Standard JVM"
            return result
        }

        // 3. Check JVM / Spring Projects (Gradle)
        Path buildGradle = root.resolve("build.gradle")
        Path buildGradleKts = root.resolve("build.gradle.kts")
        if (Files.exists(buildGradle) || Files.exists(buildGradleKts)) {
            Path activeGradle = Files.exists(buildGradle) ? buildGradle : buildGradleKts
            result.language = "Java/Kotlin/Groovy"
            result.buildTool = "Gradle"
            result.framework = detectSpringInFile(activeGradle) ? "Spring Boot / Spring" : "Standard JVM"
            return result
        }

        return result
    }

    private String detectNodePackageManager(Path root) {
        if (Files.exists(root.resolve("yarn.lock"))) return "Yarn"
        if (Files.exists(root.resolve("pnpm-lock.yaml"))) return "pnpm"
        if (Files.exists(root.resolve("package-lock.json"))) return "npm"
        return "npm (no lockfile)"
    }

    private String detectNodeFramework(Path packageJsonPath) {
        try {
            def json = new JsonSlurper().parse(packageJsonPath.toFile())
            def allDeps = [:]
            if (json.dependencies) allDeps.putAll(json.dependencies)
            if (json.devDependencies) allDeps.putAll(json.devDependencies)

            if (allDeps.containsKey("next")) return "Next.js (React)"
            if (allDeps.containsKey("react")) return "React"
            if (allDeps.containsKey("@angular/core")) return "Angular"
            if (allDeps.containsKey("vue")) return "Vue.js"
            return "Node.js"
        } catch (Exception e) {
            return "Node.js (Unparseable package.json)"
        }
    }

    private boolean detectSpringInFile(Path buildFile) {
        try {
            String content = buildFile.toFile().text
            return content.contains("org.springframework.boot") || content.contains("org.springframework")
        } catch (Exception e) {
            return false
        }
    }
}
