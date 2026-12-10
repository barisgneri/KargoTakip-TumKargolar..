package com.barisproduction.kargo.common.service

import android.content.Context
import com.google.android.gms.common.moduleinstall.ModuleInstall
import com.google.android.gms.common.moduleinstall.ModuleInstallRequest
import com.google.mlkit.vision.codescanner.GmsBarcodeScannerOptions
import com.google.mlkit.vision.codescanner.GmsBarcodeScanning
import com.google.mlkit.vision.barcode.common.Barcode
import kotlinx.coroutines.tasks.await

class AndroidBarcodeScannerService(
    private val context: Context
) : BarcodeScannerService {

    private val options = GmsBarcodeScannerOptions.Builder()
        .setBarcodeFormats(Barcode.FORMAT_ALL_FORMATS)
        .enableAutoZoom()
        .build()

    private val scanner = GmsBarcodeScanning.getClient(context, options)
    private val moduleInstallClient = ModuleInstall.getClient(context)

    override suspend fun startScan(): String? {
        return try {
            val moduleResponse = moduleInstallClient.areModulesAvailable(scanner).await()
            if (!moduleResponse.areModulesAvailable()) {
                val moduleInstallRequest = ModuleInstallRequest.newBuilder()
                    .addApi(scanner)
                    .build()
                moduleInstallClient.installModules(moduleInstallRequest).await()
            }
            val result = scanner.startScan().await()
            result.rawValue
        } catch (e: Exception) {
            null
        }
    }
}
