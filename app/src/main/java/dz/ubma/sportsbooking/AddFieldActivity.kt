package dz.ubma.sportsbooking

import dz.ubma.sportsbooking.data.model.Field

class AddFieldActivity : FieldFormActivity() {

    override val savedMessage = "Field sent! It will be visible after approval."

    override fun bindViews() {
        setContentView(R.layout.activity_add_field)

        etName = findViewById(R.id.etFieldName)
        etLocation = findViewById(R.id.etFieldLocation)
        etCapacity = findViewById(R.id.etFieldCapacity)
        etPrice = findViewById(R.id.etFieldPrice)
        etOpenHour = findViewById(R.id.etFieldOpenHour)
        etCloseHour = findViewById(R.id.etFieldCloseHour)
        etDescription = findViewById(R.id.etFieldDescription)
        ivPreview = findViewById(R.id.ivFieldPreview)
        btnImage = findViewById(R.id.btnSelectImage)
        btnMap = findViewById(R.id.btnFieldMap)
        btnSave = findViewById(R.id.btnAddField)
    }

    override fun fillForm() {
        etOpenHour.setText(Field.DEFAULT_OPEN_HOUR.toString())
        etCloseHour.setText(Field.DEFAULT_CLOSE_HOUR.toString())
    }

    // The dark "add image" panel covers the photo: hide it once there is one.
    // It stays clickable, so the link can still be changed.
    override fun onImageChanged() {
        btnImage.alpha = if (imageUrl.isBlank()) 1f else 0f
    }
}
