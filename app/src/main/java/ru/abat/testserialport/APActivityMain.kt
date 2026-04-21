package ru.abat.testserialport

import android.os.Bundle
import android.os.ParcelFileDescriptor
import android.os.PersistableBundle
import android.util.Log
import android.view.ViewGroup
import android.widget.LinearLayout
import androidx.annotation.ColorInt
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.widget.AppCompatButton
import androidx.appcompat.widget.AppCompatTextView
import androidx.appcompat.widget.LinearLayoutCompat
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileDescriptor
import java.io.FileInputStream
import java.io.FileOutputStream
import java.util.concurrent.TimeUnit
import kotlin.math.log

class APActivityMain
: AppCompatActivity() {

    companion object {
        private const val TAG = "APActivityMain"

        private external fun configureStreams(
            path: String,
            baudrate: Int,
            flags: Int
        ): Int

        init {
            System.loadLibrary("testserialport")
        }
    }


    private lateinit var mFis: FileInputStream
    private lateinit var mFos: FileOutputStream
    private lateinit var mFileDescriptor: ParcelFileDescriptor

    override fun onCreate(
        savedInstanceState: Bundle?
    ) {
        super.onCreate(
            savedInstanceState
        )

        val fileDev = File(
            "/dev/ttyS8"
        )

        getRoot().apply {
            outputStream.write(
                "chmod 666 ${fileDev.absolutePath}\nexit\n".toByteArray()
            )
            outputStream.flush()
            waitFor(2, TimeUnit.SECONDS)

            Log.d(TAG, "onCreate: CHMOD: ${String(inputStream.readBytes())}")
            destroy()
        }

        getRoot().apply {
            outputStream.write(
                "stty -F ${fileDev.absolutePath} 115200 cs8 cstopb\nexit\n".toByteArray() //
            )
            outputStream.flush()

            Log.d(TAG, "onCreate: waitFor")
            waitFor(2, TimeUnit.SECONDS)

            Log.d(TAG, "onCreate: process input")
            val msg = String(
                inputStream.readBytes()
            )

            Log.d(TAG, "onCreate: STTY: $msg")
            destroy()
        }

        val processRoot = getRoot()

        processRoot.outputStream.write(
            "stty -F ${fileDev.absolutePath}\nexit\n".toByteArray()
        )
        processRoot.outputStream.flush()
        processRoot.waitFor(2, TimeUnit.SECONDS)

        mFileDescriptor = configureStreams(
            fileDev.absolutePath,
            115200,
            0
        ).run {
            ParcelFileDescriptor.fromFd(
                this
            )
        }

        mFis = FileInputStream(
            mFileDescriptor.fileDescriptor
        )

        mFos = FileOutputStream(
            mFileDescriptor.fileDescriptor
        )

        val context = this
        setContentView(
            LinearLayoutCompat(
                context
            ).apply {
                orientation = LinearLayoutCompat.VERTICAL

                addView(
                    AppCompatTextView(
                        context
                    ).apply {
                        layoutParams = ViewGroup.LayoutParams(
                            -1,
                            -2
                        )
                        setTextColor(
                            0xff000000.toInt()
                        )

                        text = String(
                            processRoot.inputStream.readBytes()
                        )
                    }
                )

                addView(
                    AppCompatTextView(
                        context
                    ).apply {
                        layoutParams = ViewGroup.LayoutParams(
                            -1,
                            -2
                        )
                        setTextColor(
                            0xff000000.toInt()
                        )
                        listenChanges(
                            this
                        )
                    }
                )

                addView(
                    AppCompatButton(
                        context
                    ).apply {
                        layoutParams = ViewGroup.LayoutParams(
                            -1,
                            -2
                        )
                        text = "Send"

                        setTextColor(
                            0xff000000.toInt()
                        )

                        setOnClickListener {
                            mFos.write(
                                byteArrayOf(
                                    0x01,
                                    0x06,
                                    0xFF.toByte(),
                                    0x00,
                                    0x00,
                                    0x00,
                                    0x00,
                                    0x00,
                                    0x00,
                                    0x00,
                                    0x00,
                                    0x00,
                                    0x00,
                                    0x00,
                                    0x00,
                                    0xD3.toByte(),
                                    0x47
                                )
                            )
                        }
                    }
                )
            }
        )
    }

    private inline fun getRoot() = Runtime.getRuntime().exec(
        "su"
    )

    private inline fun listenChanges(
        textView: AppCompatTextView
    ) {
        Thread {
            val buffer = ByteArray(32)

            while (true) {
                mFis.read(
                    buffer
                )

                runOnUiThread {
                    textView.text = buffer.contentToString()
                }
            }
        }.start()
    }

}