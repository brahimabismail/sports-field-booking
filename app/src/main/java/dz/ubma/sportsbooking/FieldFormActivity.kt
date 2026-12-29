package dz.ubma.sportsbooking

import android.content.DialogInterface
import android.graphics.drawable.ColorDrawable
import android.os.Bundle
import android.text.InputType
import android.util.Patterns
import android.view.View
import android.widget.Button
import android.widget.EditText
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AlertDialog
import androidx.lifecycle.ViewModelProvider
import com.bumptech.glide.Glide
import com.google.firebase.firestore.FirebaseFirestore
import dz.ubma.sportsbooking.data.model.Field
import dz.ubma.sportsbooking.data.model.FieldStatus
import dz.ubma.sportsbooking.data.model.statusAfterEdit
import dz.ubma.sportsbooking.data.repository.FieldRepository
import dz.ubma.sportsbooking.ui.owner.FieldFormViewModel
import dz.ubma.sportsbooking.ui.owner.FieldFormViewModelFactory

/**
 * Shared logic of the Add Field and Edit Field screens:
 * validation, image link and saving. The two screens only differ in their layout.
 */
abstract class FieldFormActivity : ProtectedActivity() {

    protected lateinit var etName: EditText
    protected lateinit var etLocation: EditText
    protected lateinit var etCapacity: EditText
    protected lateinit var etPrice: EditText
    protected lateinit var etOpenHour: EditText
    protected lateinit var etCloseHour: EditText
    protected lateinit var etDescription: EditText
    protected lateinit var ivPreview: ImageView
    protected lateinit var btnImage: View
    protected lateinit var btnMap: Button
    protected lateinit var btnSave: Button

    private lateinit var viewModel: FieldFormViewModel

    protected var imageUrl = ""
        private set

    // Exact place chosen on the map (optional)
    private var latitude: Double? = null
    private var longitude: Double? = null

    private val pickLocation = registerForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        val data = result.data
        if (result.resultCode == RESULT_OK && data != null) {
            showMapPoint(
                data.getDoubleExtra(PickLocationActivity.EXTRA_LATITUDE, 0.0),
                data.getDoubleExtra(PickLocationActivity.EXTRA_LONGITUDE, 0.0)
            )
        }
    }

    /** Sets the layout and assigns all the views above. */
    protected abstract fun bindViews()

    /** The field before the changes, or null for a new field. */
    protected open fun originalField(): Field? = null

    /** Fills the form when the screen is opened for the first time. */
    protected open fun fillForm() {}

    /** Called every time the image link changes. */
    protected open fun onImageChanged() {}

    protected abstract val savedMessage: String

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // Authentication guard: nobody signed in -> Login (back stack cleared)
        if (!requireAuthenticated()) return

        bindViews()

        val factory = FieldFormViewModelFactory(
            FieldRepository(FirebaseFirestore.getInstance())
        )
        viewModel = ViewModelProvider(this, factory)[FieldFormViewModel::class.java]

        if (savedInstanceState == null) {
            showImage("")
            showMapPoint(originalField()?.latitude, originalField()?.longitude)
            fillForm()
        } else {
            // Screen rotated: Android restores the texts, we restore the image and the place
            showImage(savedInstanceState.getString(KEY_IMAGE_URL).orEmpty())
            if (savedInstanceState.containsKey(KEY_LATITUDE)) {
                showMapPoint(
                    savedInstanceState.getDouble(KEY_LATITUDE),
                    savedInstanceState.getDouble(KEY_LONGITUDE)
                )
            }
        }

        btnMap.setOnClickListener {
            pickLocation.launch(
                PickLocationActivity.newIntent(
                    this,
                    etLocation.text.toString().trim(),
                    latitude,
                    longitude
                )
            )
        }

        btnImage.setOnClickListener { askImageLink() }
        btnSave.setOnClickListener { readForm()?.let { save(it) } }

        val saveText = btnSave.text
        viewModel.isSaving.observe(this) { isSaving ->
            btnSave.isEnabled = !isSaving
            btnSave.text = if (isSaving) "SAVING..." else saveText
        }

        viewModel.saved.observe(this) { saved ->
            if (saved) {
                showMessage(savedMessage)
                finish()
            }
        }

        viewModel.error.observe(this) { error ->
            if (error != null) {
                showMessage(error)
                viewModel.errorShown()
            }
        }
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        outState.putString(KEY_IMAGE_URL, imageUrl)
        latitude?.let { outState.putDouble(KEY_LATITUDE, it) }
        longitude?.let { outState.putDouble(KEY_LONGITUDE, it) }
    }

    private fun showMapPoint(latitude: Double?, longitude: Double?) {
        this.latitude = latitude
        this.longitude = longitude

        btnMap.text = if (latitude != null && longitude != null) {
            "✓ LOCATION SELECTED - CHANGE"
        } else {
            "CHOOSE ON MAP"
        }
    }

    protected fun showImage(url: String) {
        imageUrl = url

        val placeholder = ColorDrawable(getColor(R.color.background_elevated))
        Glide.with(this)
            .load(url.ifBlank { null })
            .placeholder(placeholder)
            .error(placeholder)
            .centerCrop()
            .into(ivPreview)

        onImageChanged()
    }

    private fun save(field: Field) {
        val original = originalField()

        val losesApproval = original?.status == FieldStatus.ACTIVE &&
                field.statusAfterEdit(original) == FieldStatus.PENDING

        if (!losesApproval) {
            viewModel.save(field, original)
            return
        }

        AlertDialog.Builder(this)
            .setTitle("New approval needed")
            .setMessage(
                "You changed the name, the location, the description or the photo. " +
                        "Customers will not see this field until an admin approves it again."
            )
            .setNegativeButton("Cancel", null)
            .setPositiveButton("Save") { _, _ -> viewModel.save(field, original) }
            .show()
    }

    /** Returns the field, or null after marking the first invalid input. */
    private fun readForm(): Field? {
        val name = etName.text.toString().trim()
        val location = etLocation.text.toString().trim()
        val capacity = etCapacity.text.toString().trim().toLongOrNull() ?: 0
        val price = etPrice.text.toString().trim().toLongOrNull() ?: 0
        val openHour = etOpenHour.text.toString().trim().toLongOrNull() ?: -1
        val closeHour = etCloseHour.text.toString().trim().toLongOrNull() ?: -1
        val description = etDescription.text.toString().trim()

        // The length limits are the same as in firestore.rules
        when {
            name.isEmpty() -> showInputError(etName, "Enter the field name")
            name.length > 100 -> showInputError(etName, "Maximum 100 characters")
            location.isEmpty() -> showInputError(etLocation, "Enter the location")
            location.length > 200 -> showInputError(etLocation, "Maximum 200 characters")
            capacity !in 1..11 -> showInputError(etCapacity, "Enter a number from 1 to 11")
            price <= 0 -> showInputError(etPrice, "Enter a valid price")
            openHour !in 0..23 -> showInputError(etOpenHour, "From 0 to 23")
            closeHour !in 1..24 -> showInputError(etCloseHour, "From 1 to 24")
            closeHour <= openHour -> showInputError(etCloseHour, "Must be after opening")
            description.length > 2000 -> showInputError(etDescription, "Maximum 2000 characters")

            else -> return Field(
                id = originalField()?.id.orEmpty(),
                name = name,
                location = location,
                price = price,
                description = description,
                imageUrl = imageUrl,
                capacity = capacity,
                openHour = openHour,
                closeHour = closeHour,
                latitude = latitude,
                longitude = longitude
            )
        }
        return null
    }

    private fun showInputError(input: EditText, message: String) {
        input.error = message
        input.requestFocus()
    }

    private fun askImageLink() {
        val input = EditText(this).apply {
            inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_VARIATION_URI
            hint = "https://..."
            setText(imageUrl)
        }

        val margin = (20 * resources.displayMetrics.density).toInt()
        val container = FrameLayout(this).apply {
            setPadding(margin, 0, margin, 0)
            addView(input)
        }

        val dialog = AlertDialog.Builder(this)
            .setTitle("Image link")
            .setMessage("Paste the link of a field photo. Leave it empty for no photo.")
            .setView(container)
            .setNegativeButton("Cancel", null)
            .setPositiveButton("OK", null)
            .create()

        // Set here, so that an invalid link keeps the dialog open
        dialog.setOnShowListener {
            dialog.getButton(DialogInterface.BUTTON_POSITIVE).setOnClickListener {
                val url = input.text.toString().trim()

                if (url.isEmpty() || isValidImageLink(url)) {
                    showImage(url)
                    dialog.dismiss()
                } else {
                    input.error = "Enter a valid link starting with https://"
                }
            }
        }
        dialog.show()
    }

    // Android blocks plain http images, so only https is accepted
    private fun isValidImageLink(url: String): Boolean {
        return url.length <= 2000 &&
                url.startsWith("https://") &&
                Patterns.WEB_URL.matcher(url).matches()
    }

    private fun showMessage(message: String) {
        Toast.makeText(this, message, Toast.LENGTH_SHORT).show()
    }

    companion object {
        private const val KEY_IMAGE_URL = "image_url"
        private const val KEY_LATITUDE = "map_latitude"
        private const val KEY_LONGITUDE = "map_longitude"
    }
}
