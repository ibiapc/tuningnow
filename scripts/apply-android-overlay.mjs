import fs from 'node:fs';
import path from 'node:path';

const root = process.cwd();
const androidMain = path.join(root, 'android', 'app', 'src', 'main');
const overlay = path.join(root, 'android-overlay');

function copyDirRecursive(src, dst) {
  if (!fs.existsSync(src)) return;
  fs.mkdirSync(dst, { recursive: true });
  for (const entry of fs.readdirSync(src, { withFileTypes: true })) {
    const srcPath = path.join(src, entry.name);
    const dstPath = path.join(dst, entry.name);
    if (entry.isDirectory()) {
      copyDirRecursive(srcPath, dstPath);
    } else {
      fs.copyFileSync(srcPath, dstPath);
    }
  }
}

// 0. Remove default Capacitor MainActivity.java so it doesn't collide with our MainActivity.kt
const defaultJavaMain = path.join(androidMain, 'java', 'com', 'ibiapc', 'tuningnow', 'MainActivity.java');
if (fs.existsSync(defaultJavaMain)) {
  fs.unlinkSync(defaultJavaMain);
  console.log('Removed default MainActivity.java');
}

// 1. Copy Kotlin sources and XML resources
copyDirRecursive(path.join(overlay, 'java'), path.join(androidMain, 'java'));
copyDirRecursive(path.join(overlay, 'res'), path.join(androidMain, 'res'));

// 2. Patch AndroidManifest.xml cleanly
const manifestPath = path.join(androidMain, 'AndroidManifest.xml');
let manifest = fs.readFileSync(manifestPath, 'utf-8');

const permissions = [
  'android.permission.RECORD_AUDIO',
  'android.permission.VIBRATE',
  'android.permission.WAKE_LOCK'
];
for (const perm of permissions) {
  if (!manifest.includes(perm)) {
    manifest = manifest.replace(
      '</manifest>',
      `    <uses-permission android:name="${perm}" />\n</manifest>`
    );
  }
}

// Ensure singleTask launchMode on MainActivity so widget intents reuse the running instance
if (!manifest.includes('android:launchMode=')) {
  manifest = manifest.replace(
    'android:name=".MainActivity"',
    'android:name=".MainActivity"\n            android:launchMode="singleTask"'
  );
}

// Add Widget receiver if missing
const receiverXml = [
  '',
  '        <receiver',
  '            android:name=".TuningWidgetProvider"',
  '            android:exported="true"',
  '            android:label="TuningNow 2×2">',
  '            <intent-filter>',
  '                <action android:name="android.appwidget.action.APPWIDGET_UPDATE" />',
  '            </intent-filter>',
  '            <meta-data',
  '                android:name="android.appwidget.provider"',
  '                android:resource="@xml/tuning_widget_info" />',
  '        </receiver>',
  ''
].join('\n');

if (!manifest.includes('TuningWidgetProvider')) {
  manifest = manifest.replace('</application>', `${receiverXml}    </application>`);
}

fs.writeFileSync(manifestPath, manifest, 'utf-8');

// 3. Ensure Kotlin plugin is enabled in android/app/build.gradle
const appGradlePath = path.join(root, 'android', 'app', 'build.gradle');
let appGradle = fs.readFileSync(appGradlePath, 'utf-8');
if (!appGradle.includes('kotlin-android')) {
  appGradle = appGradle.replace(
    "apply plugin: 'com.android.application'",
    "apply plugin: 'com.android.application'\napply plugin: 'kotlin-android'"
  );
}
if (!appGradle.includes('kotlinOptions')) {
  appGradle = appGradle.replace(
    'android {',
    "android {\n    kotlinOptions {\n        jvmTarget = '17'\n    }"
  );
}
if (!appGradle.includes('kotlin-stdlib')) {
  appGradle = appGradle.replace(
    'dependencies {',
    'dependencies {\n    implementation "org.jetbrains.kotlin:kotlin-stdlib:1.9.24"'
  );
}
fs.writeFileSync(appGradlePath, appGradle, 'utf-8');

// 4. Ensure Kotlin Gradle plugin classpath exists in root android/build.gradle
const rootGradlePath = path.join(root, 'android', 'build.gradle');
let rootGradle = fs.readFileSync(rootGradlePath, 'utf-8');
if (!rootGradle.includes('kotlin-gradle-plugin')) {
  rootGradle = rootGradle.replace(
    'dependencies {',
    'dependencies {\n        classpath "org.jetbrains.kotlin:kotlin-gradle-plugin:1.9.24"'
  );
}
fs.writeFileSync(rootGradlePath, rootGradle, 'utf-8');

console.log('TuningNow Android overlay applied successfully.');
