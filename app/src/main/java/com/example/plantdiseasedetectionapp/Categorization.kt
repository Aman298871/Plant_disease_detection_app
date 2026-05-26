package com.example.plantdiseasedetectionapp

import android.content.res.AssetManager
import android.graphics.Bitmap
import org.tensorflow.lite.Interpreter
import java.io.FileInputStream
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.nio.MappedByteBuffer
import java.nio.channels.FileChannel
import java.util.PriorityQueue

/*
 * This class is used for:
 * 1. Loading TensorFlow Lite model
 * 2. Loading labels
 * 3. Converting image into ByteBuffer
 * 4. Running prediction on image
 * 5. Returning best result
 */

class Categorization(
    assetManager: AssetManager,
    modelPath: String,
    labelPath: String,
    inputSize: Int
) {

    // Size of model input image (example: 224)
    private val INPUT_SIZE = inputSize

    // Used for image normalization
    private val IMAGE_MEAN = 0
    private val IMAGE_STD = 255.0f

    // Number of RGB channels
    private val PIXEL_SIZE = 3

    // Maximum prediction results to show
    private val MAX_RESULTS = 1

    // Minimum confidence threshold
    private val THRESHOLD = 0.4f

    // TensorFlow Lite Interpreter
    private var interpreter: Interpreter

    // Labels list
    private var labels: List<String>

    /*
     * Data class for storing prediction result
     */
    data class Recognition(
        var id: String = "",
        var title: String = "",
        var confidence: Float = 0f
    ) {
        override fun toString(): String {
            return "title = $title, confidence = $confidence"
        }
    }

    /*
     * init block runs automatically when class object is created
     */
    init {

        // Load .tflite model
        interpreter = Interpreter(loadModelFile(assetManager, modelPath))

        // Load labels.txt
        labels = loadLabelList(assetManager, labelPath)
    }

    /*
     * Load labels from assets folder
     */
    private fun loadLabelList(
        assetManager: AssetManager,
        labelPath: String
    ): List<String> {

        return assetManager.open(labelPath)
            .bufferedReader()
            .useLines { it.toList() }
    }

    /*
     * Load TensorFlow Lite model file from assets
     */
    private fun loadModelFile(
        assetManager: AssetManager,
        modelPath: String
    ): MappedByteBuffer {

        val fileDescriptor = assetManager.openFd(modelPath)

        val inputStream = FileInputStream(fileDescriptor.fileDescriptor)

        val fileChannel = inputStream.channel

        val startOffset = fileDescriptor.startOffset

        val declaredLength = fileDescriptor.declaredLength

        return fileChannel.map(
            FileChannel.MapMode.READ_ONLY,
            startOffset,
            declaredLength
        )
    }

    /*
     * Main function to recognize image
     */
    fun recognizeImage(bitmap: Bitmap): List<Recognition> {

        // Resize bitmap according to model input size
        val scaledBitmap = Bitmap.createScaledBitmap(
            bitmap,
            INPUT_SIZE,
            INPUT_SIZE,
            false
        )

        // Convert image into ByteBuffer
        val byteBuffer = convertBitmapToByteBuffer(scaledBitmap)

        // Output array
        val result = Array(1) { FloatArray(labels.size) }

        // Run model
        interpreter.run(byteBuffer, result)

        // Return sorted results
        return getSortedResult(result)
    }

    /*
     * Sort predictions according to confidence
     */
    private fun getSortedResult(
        labelProbArray: Array<FloatArray>
    ): List<Recognition> {

        val pq = PriorityQueue(
            MAX_RESULTS,
            Comparator<Recognition> { lhs, rhs ->
                java.lang.Float.compare(rhs.confidence, lhs.confidence)
            }
        )

        for (i in labels.indices) {

            val confidence = labelProbArray[0][i]

            // Only add if confidence is above threshold
            if (confidence > THRESHOLD) {

                pq.add(
                    Recognition(
                        id = i.toString(),
                        title = labels[i],
                        confidence = confidence
                    )
                )
            }
        }

        val recognitions = ArrayList<Recognition>()

        val recognitionsSize = Math.min(pq.size, MAX_RESULTS)

        for (i in 0 until recognitionsSize) {
            recognitions.add(pq.poll()!!)
        }

        return recognitions
    }

    /*
     * Convert bitmap image into ByteBuffer
     * TensorFlow Lite model accepts ByteBuffer input
     */
    private fun convertBitmapToByteBuffer(
        bitmap: Bitmap
    ): ByteBuffer {

        val byteBuffer = ByteBuffer.allocateDirect(
            4 * INPUT_SIZE * INPUT_SIZE * PIXEL_SIZE
        )

        byteBuffer.order(ByteOrder.nativeOrder())

        val intValues = IntArray(INPUT_SIZE * INPUT_SIZE)

        // Get bitmap pixels
        bitmap.getPixels(
            intValues,
            0,
            bitmap.width,
            0,
            0,
            bitmap.width,
            bitmap.height
        )

        var pixel = 0

        for (i in 0 until INPUT_SIZE) {

            for (j in 0 until INPUT_SIZE) {

                val value = intValues[pixel++]

                // Extract RGB values from pixel

                // RED
                byteBuffer.putFloat(
                    (((value shr 16) and 0xFF) - IMAGE_MEAN) / IMAGE_STD
                )

                // GREEN
                byteBuffer.putFloat(
                    (((value shr 8) and 0xFF) - IMAGE_MEAN) / IMAGE_STD
                )

                // BLUE
                byteBuffer.putFloat(
                    ((value and 0xFF) - IMAGE_MEAN) / IMAGE_STD
                )
            }
        }

        return byteBuffer
    }
}