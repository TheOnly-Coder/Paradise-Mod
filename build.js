#!/usr/bin/env node
/**
 * build.js - Node.js build script for Paradise Mod
 * Compiles the Forge 1.21 mod and outputs a JAR file.
 * 
 * Usage:
 *   node build.js          # Full build
 *   node build.js --clean   # Clean + build
 *   node build.js --only    # Build only (skip setup)
 */

const { execSync } = require('child_process');
const path = require('path');
const fs = require('fs');

const MOD_DIR = __dirname;
const args = process.argv.slice(2);
const isClean = args.includes('--clean');
const isOnly = args.includes('--only');

function run(cmd, label) {
    console.log(`\n========================================`);
    console.log(`  ${label}`);
    console.log(`========================================\n`);
    const startTime = Date.now();
    try {
        execSync(cmd, {
            cwd: MOD_DIR,
            stdio: 'inherit',
            timeout: 600000,
            maxBuffer: 50 * 1024 * 1024
        });
        const elapsed = ((Date.now() - startTime) / 1000).toFixed(1);
        console.log(`\n✅ ${label} completed in ${elapsed}s`);
        return true;
    } catch (error) {
        const elapsed = ((Date.now() - startTime) / 1000).toFixed(1);
        console.error(`\n\u274c ${label} failed after ${elapsed}s`);
        return false;
    }
}

function findJar() {
    const buildDir = path.join(MOD_DIR, 'build', 'libs');
    if (!fs.existsSync(buildDir)) return null;
    const files = fs.readdirSync(buildDir).filter(f => 
        f.endsWith('.jar') && !f.endsWith('-sources.jar') && !f.endsWith('-all.jar'));
    if (files.length === 0) return null;
    return path.join(buildDir, files[0]);
}

function main() {
    console.log('========================================');
    console.log('  Paradise Mod - Build Script');
    console.log('========================================');

    const isWindows = process.platform === 'win32';
    const gradleCmd = isWindows ? 'gradlew.bat' : './gradlew';

    if (isClean) {
        if (!run(`${gradleCmd} clean --no-daemon`, 'Clean')) process.exit(1);
    }

    if (!run(`${gradleCmd} build --no-daemon`, 'Build Mod JAR')) {
        process.exit(1);
    }

    const jarPath = findJar();
    if (jarPath) {
        const stats = fs.statSync(jarPath);
        const sizeMB = (stats.size / (1024 * 1024)).toFixed(2);
        console.log(`\n========================================`);
        console.log(`  \u{1f389} Build Successful!`);
        console.log(`========================================`);
        console.log(`  JAR: ${jarPath}`);
        console.log(`  Size: ${sizeMB} MB`);
        console.log(`========================================\n`);
    } else {
        console.error('\n\u274c Build completed but no jar file found!');
        process.exit(1);
    }
}

main();
