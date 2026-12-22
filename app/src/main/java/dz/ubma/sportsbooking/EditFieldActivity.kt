package dz.ubma.sportsbooking

import android.content.Context
import android.content.Intent
import dz.ubma.sportsbooking.data.model.Field

class EditFieldActivity : FieldFormActivity() {

    override val savedMessage = "Changes saved!"

    override fun bindViews() {
        setContentView(R.layout.activity_edit_field)

        etName = findViewById(R.id.etEditFieldName)
        etLocation = findViewById(R.id.etEditFieldLocation)
        etCapacity = findViewById(R.id.etEditFieldCapacity)
        etPrice = findViewById(R.id.etEditFieldPrice)
        etDescription = findViewById(R.id.etEditFieldDescription)
        ivPreview = findViewById(R.id.ivEditFieldPreview)
        btnImage = findViewById(R.id.btnChangeFieldImage)
        btnSave = findViewById(R.id.btnSaveFieldChanges)
    }

    override fun fieldId() = intent.getStringExtra("field_id").orEmpty()

    override fun fillForm() {
        // Without an id, saving would create a new field instead of updating
        if (fieldId().isBlank()) {
            finish()
            return
        }

        etName.setText(intent.getStringExtra("field_name"))
        etLocation.setText(intent.getStringExtra("field_location"))
        etCapacity.setText(intent.getLongExtra("field_capacity", 0L).toString())
        etPrice.setText(intent.getLongExtra("field_price", 0L).toString())
        etDescription.setText(intent.getStringExtra("field_description"))
        showImage(intent.getStringExtra("field_image").orEmpty())
    }

    companion object {
        fun newIntent(context: Context, field: Field): Intent {
            return Intent(context, EditFieldActivity::class.java).apply {
                putExtra("field_id", field.id)
                putExtra("field_name", field.name)
                putExtra("field_location", field.location)
                putExtra("field_capacity", field.capacity)
                putExtra("field_price", field.price)
                putExtra("field_description", field.description)
                putExtra("field_image", field.imageUrl)
            }
        }
    }
}
