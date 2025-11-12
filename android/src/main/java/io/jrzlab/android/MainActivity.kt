package io.jrzlab.android

import android.Manifest
import android.content.pm.PackageManager
import android.os.Bundle
import android.os.Environment
import android.util.Log
import androidx.activity.compose.setContent
import androidx.appcompat.app.AppCompatActivity
import androidx.core.app.ActivityCompat
import io.jrzlab.android.ui.AndroidApp
import io.jrzlab.common.ENABLE_DEBUG
import java.io.File

private const val RECORD_DIR = "Electrochemical/Exports"

class MainActivity : BaseActivity() {
    companion object {
        private const val TAG = "ELECDashboard"
        public lateinit var RECORDING_DIR: String
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        super.hideSystemUI()
        checkPermission()
        initFileStorage()
        setContent {
            AndroidApp(this@MainActivity.application)
        }
    }


    private fun initFileStorage() {
        if (ENABLE_DEBUG) Log.i(TAG, "#initFileStorage .1")
        if (checkStoragePermission()) {
            if (ENABLE_DEBUG) Log.i(TAG, "#initFileStorage .2")
            initFileStorageImpl()
        }
    }

    private fun initFileStorageImpl() {
        var dir = this.getExternalFilesDir(RECORD_DIR)?.absolutePath
            ?: (this.filesDir.absolutePath + "/" + RECORD_DIR)
        val index = dir.indexOf("/Android")
        RECORDING_DIR = if (index > -1) {
            dir.substring(0, index) + "/" + Environment.DIRECTORY_DOCUMENTS + "/" + RECORD_DIR
        } else {
            dir
        }
        // init file
        val file = File(RECORDING_DIR)
        if (!file.exists()) {
            val success = file.mkdirs()
            Log.i(TAG, "File storage init success?: $success")
            if (!success) {
                // backup dir
                dir = "/sdcard/" + Environment.DIRECTORY_DOCUMENTS + "/" + RECORD_DIR
                val backupFile = File(dir)
                if (!backupFile.exists()) {
                    val success2 = backupFile.mkdirs()
                    Log.i(TAG, "File storage init success2?: $success2")
                }
                RECORDING_DIR = dir
            }
        }
        Log.i(TAG, "File storage init done.")
    }

    fun checkPermission(): Boolean {
        return checkBlePermission() && checkStoragePermission()
    }

    fun checkBlePermission(): Boolean {
        if (ActivityCompat.checkSelfPermission(
                this,
                Manifest.permission.BLUETOOTH
            ) != PackageManager.PERMISSION_GRANTED
            || ActivityCompat.checkSelfPermission(
                this,
                Manifest.permission.BLUETOOTH_ADMIN
            ) != PackageManager.PERMISSION_GRANTED
            || ActivityCompat.checkSelfPermission(
                this,
                Manifest.permission.BLUETOOTH_PRIVILEGED
            ) != PackageManager.PERMISSION_GRANTED
//            || ActivityCompat.checkSelfPermission(this, BLUETOOTH_ADVERTISE) != PackageManager.PERMISSION_GRANTED
//            || ActivityCompat.checkSelfPermission(this, BLUETOOTH_SERVICE) != PackageManager.PERMISSION_GRANTED
            || ActivityCompat.checkSelfPermission(
                this,
                Manifest.permission.BLUETOOTH_SCAN
            ) != PackageManager.PERMISSION_GRANTED
            || ActivityCompat.checkSelfPermission(
                this,
                Manifest.permission.BLUETOOTH_CONNECT
            ) != PackageManager.PERMISSION_GRANTED
            || ActivityCompat.checkSelfPermission(
                this,
                Manifest.permission.ACCESS_FINE_LOCATION
            ) != PackageManager.PERMISSION_GRANTED
        ) {
            ActivityCompat.requestPermissions(
                this,
                arrayOf(
                    Manifest.permission.BLUETOOTH,
                    Manifest.permission.BLUETOOTH_ADMIN,
                    Manifest.permission.BLUETOOTH_PRIVILEGED,
//                    BLUETOOTH_ADVERTISE,
//                    BLUETOOTH_SERVICE,
                    Manifest.permission.BLUETOOTH_SCAN,
                    Manifest.permission.BLUETOOTH_CONNECT,
                    Manifest.permission.ACCESS_FINE_LOCATION
                ),
                1
            )
            return false
        }
        return true
    }

    private fun checkStoragePermission(): Boolean {
        if (ActivityCompat.checkSelfPermission(
                this,
                Manifest.permission.WRITE_EXTERNAL_STORAGE
            ) != PackageManager.PERMISSION_GRANTED
            || ActivityCompat.checkSelfPermission(
                this,
                Manifest.permission.READ_EXTERNAL_STORAGE
            ) != PackageManager.PERMISSION_GRANTED
        ) {
            ActivityCompat.requestPermissions(
                this,
                arrayOf(
                    Manifest.permission.WRITE_EXTERNAL_STORAGE,
                    Manifest.permission.READ_EXTERNAL_STORAGE,
                ),
                2
            )
            return false
        }
        return true
    }

    override fun onRequestPermissionsResult(
        requestCode: Int,
        permissions: Array<String?>,
        grantResults: IntArray
    ) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        if (requestCode == 1) {
            // scan();
        }
        if (requestCode == 2) {
            initFileStorageImpl()
        }
    }
}