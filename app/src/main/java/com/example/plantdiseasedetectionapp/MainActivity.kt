package com.example.plantdiseasedetectionapp

import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.os.Bundle
import android.provider.MediaStore
import android.view.MenuItem
import android.widget.Button
import android.widget.ImageView
import android.widget.TextView
import androidx.appcompat.app.ActionBarDrawerToggle
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.widget.Toolbar
import androidx.core.view.GravityCompat
import androidx.drawerlayout.widget.DrawerLayout
import com.google.android.material.navigation.NavigationView
import me.ibrahimsn.lib.SmoothBottomBar

class MainActivity :
    AppCompatActivity(),
    NavigationView.OnNavigationItemSelectedListener {

    // TensorFlow Class
    private lateinit var mCategorization: Categorization

    // Bitmap
    private lateinit var mBitmap: Bitmap

    // Views
    private lateinit var imageView: ImageView
    private lateinit var resultText: TextView

    private lateinit var cameraButton: Button
    private lateinit var galleryButton: Button
    private lateinit var detectButton: Button

    // Drawer
    private lateinit var drawerLayout: DrawerLayout
    private lateinit var navigationView: NavigationView
    private lateinit var toolbar: Toolbar

    // Bottom Nav
    private lateinit var bottomNav: SmoothBottomBar

    // Request Codes
    private val CAMERA_REQUEST_CODE = 1
    private val GALLERY_REQUEST_CODE = 2

    // Model Info
    private val INPUT_SIZE = 224
    private val MODEL_PATH = "plant_disease_model.tflite"
    private val LABEL_PATH = "Plant_labels.txt"

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        setContentView(R.layout.activity_main)

        /*
         * Initialize Views
         */
        imageView = findViewById(R.id.mphotoimageview)

        resultText = findViewById(R.id.mResulttextview)

        cameraButton = findViewById(R.id.mCamerabtn)

        galleryButton = findViewById(R.id.mGallerybtn)

        detectButton = findViewById(R.id.mdetectbtn)

        /*
         * Toolbar Setup
         */
        toolbar = findViewById(R.id.toolbar)

        setSupportActionBar(toolbar)

        /*
         * Drawer Layout Setup
         */
        drawerLayout = findViewById(R.id.drawerLayout)

        navigationView = findViewById(R.id.nav_views)

        navigationView.setNavigationItemSelectedListener(this)

        val toggle = ActionBarDrawerToggle(
            this,
            drawerLayout,
            toolbar,
            R.string.navigation_drawer_open,
            R.string.navigation_drawer_close
        )

        drawerLayout.addDrawerListener(toggle)

        toggle.syncState()

        /*
         * Bottom Navigation
         */
        bottomNav = findViewById(R.id.bottom_nav)

        bottomNav.itemActiveIndex = 0

        bottomNav.setOnItemSelectedListener { index ->

            when (index) {

                0 -> {
                    true
                }

                1 -> {

                    startActivity(
                        Intent(
                            this,
                            CommonRemedies::class.java
                        )
                    )

                    true
                }

                2 -> {

                    startActivity(
                        Intent(
                            this,
                            AboutUs::class.java
                        )
                    )

                    true
                }

                else -> false
            }
        }

        /*
         * TensorFlow Initialization
         */
        mCategorization = Categorization(
            assets,
            MODEL_PATH,
            LABEL_PATH,
            INPUT_SIZE
        )

        /*
         * Load Default Image
         */
        try {

            assets.open("automn.jpg").use {

                mBitmap = BitmapFactory.decodeStream(it)

                mBitmap = scaleImage(mBitmap)

                imageView.setImageBitmap(mBitmap)
            }

        } catch (e: Exception) {

            e.printStackTrace()

            resultText.text = "Default image not found!"
        }

        /*
         * Camera Button
         */
        cameraButton.setOnClickListener {

            val intent =
                Intent(MediaStore.ACTION_IMAGE_CAPTURE)

            startActivityForResult(
                intent,
                CAMERA_REQUEST_CODE
            )
        }

        /*
         * Gallery Button
         */
        galleryButton.setOnClickListener {

            val intent = Intent()

            intent.type = "image/*"

            intent.action = Intent.ACTION_GET_CONTENT

            startActivityForResult(
                intent,
                GALLERY_REQUEST_CODE
            )
        }

        /*
         * Detect Button
         */
        detectButton.setOnClickListener {

            val results =
                mCategorization.recognizeImage(mBitmap)

            if (results.isNotEmpty()) {

                resultText.text =
                    "Disease : ${results[0].title}\n\nConfidence : ${
                        String.format(
                            "%.2f",
                            results[0].confidence * 100
                        )
                    }%"
            }

            else {

                resultText.text =
                    "No Disease Detected"
            }
        }
    }

    /*
     * Activity Result
     */
    override fun onActivityResult(
        requestCode: Int,
        resultCode: Int,
        data: Intent?
    ) {

        super.onActivityResult(
            requestCode,
            resultCode,
            data
        )

        if (resultCode == RESULT_OK) {

            // Camera
            if (requestCode == CAMERA_REQUEST_CODE) {

                mBitmap =
                    data?.extras?.get("data") as Bitmap

                mBitmap = scaleImage(mBitmap)

                imageView.setImageBitmap(mBitmap)
            }

            // Gallery
            else if (requestCode == GALLERY_REQUEST_CODE) {

                val uri = data?.data

                if (uri != null) {

                    mBitmap =
                        MediaStore.Images.Media.getBitmap(
                            this.contentResolver,
                            uri
                        )

                    mBitmap = scaleImage(mBitmap)

                    imageView.setImageBitmap(mBitmap)
                }
            }
        }
    }

    /*
     * Resize Image
     */
    private fun scaleImage(
        bitmap: Bitmap
    ): Bitmap {

        val width = bitmap.width

        val height = bitmap.height

        val scaleWidth =
            INPUT_SIZE.toFloat() / width

        val scaleHeight =
            INPUT_SIZE.toFloat() / height

        val matrix = Matrix()

        matrix.postScale(
            scaleWidth,
            scaleHeight
        )

        return Bitmap.createBitmap(
            bitmap,
            0,
            0,
            width,
            height,
            matrix,
            true
        )
    }

    /*
     * Navigation Drawer Clicks
     */
    override fun onNavigationItemSelected(
        item: MenuItem
    ): Boolean {

        when (item.itemId) {

            R.id.about -> {

                startActivity(
                    Intent(
                        this,
                        AboutUs::class.java
                    )
                )
            }

            R.id.remedy -> {

                startActivity(
                    Intent(
                        this,
                        CommonRemedies::class.java
                    )
                )
            }
        }

        drawerLayout.closeDrawer(
            GravityCompat.START
        )

        return true
    }

    /*
     * Back Press
     */
    override fun onBackPressed() {

        if (
            drawerLayout.isDrawerOpen(
                GravityCompat.START
            )
        ) {

            drawerLayout.closeDrawer(
                GravityCompat.START
            )
        }

        else {

            super.onBackPressed()
        }
    }
}