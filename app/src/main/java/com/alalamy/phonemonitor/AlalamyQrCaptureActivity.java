package com.alalamy.phonemonitor;

/**
 * Dedicated QR capture activity for ALALAMY.
 * Keeping a concrete app-owned activity avoids relying on an external scanner
 * or an implicit launch target on devices with unusual package resolution.
 */
public class AlalamyQrCaptureActivity extends com.journeyapps.barcodescanner.CaptureActivity {
}
