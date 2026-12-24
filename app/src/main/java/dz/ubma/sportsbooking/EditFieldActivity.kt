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
        etOpenHour = findViewById(R.id.etEditFieldOpenHour)
        etCloseHour = findViewById(R.id.etEditFieldCloseHour)
        etDescription = findViewById(R.id.etEditFieldDescription)
        ivPreview = findViewById(R.id.ivEditFieldPreview)
        btnImage = findViewById(R.id.btnChangeFieldImage)
        btnMap = findViewById(R.id.btnEditFieldMap)
        btnSave = findViewById(R.id.btnSaveFieldChanges)
    }

    override fun originalField() = intent.getField()

    override fun fillForm() {
        val field = originalField()

        // Without an id, there is nothing to update
        if (field.id.isBlank()) {
            finish()
            return
        }

        etName.setText(field.name)
        etLocation.setText(field.location)
        etCapacity.setText(field.capacity.toString())
        etPrice.setText(field.price.toString())
        etOpenHour.setText(field.openHour.toString())
        etCloseHour.setText(field.closeHour.toString())
        etDescription.setText(field.description)
        showImage(field.imageUrl)
    }

    companion object {
        fun newIntent(context: Context, field: Field): Intent =
            Intent(context, EditFieldActivity::class.java).putField(field)
    }
}
