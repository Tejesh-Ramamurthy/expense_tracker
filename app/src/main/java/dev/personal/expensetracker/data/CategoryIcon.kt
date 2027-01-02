package dev.personal.expensetracker.data

import androidx.annotation.DrawableRes
import dev.personal.expensetracker.R
import dev.personal.expensetracker.sms.Categories

/** The names are stored in the database, so they must never change. */
enum class CategoryIcon(val label: String, @param:DrawableRes val drawable: Int) {
    FOOD("Food", R.drawable.ic_cat_food),
    GROCERIES("Basket", R.drawable.ic_cat_groceries),
    TRANSPORT("Car", R.drawable.ic_cat_transport),
    SHOPPING("Shopping bag", R.drawable.ic_cat_shopping),
    BILLS("Receipt", R.drawable.ic_cat_bills),
    ENTERTAINMENT("Film", R.drawable.ic_cat_entertainment),
    HEALTH("Medical bag", R.drawable.ic_cat_health),
    TRAVEL("Plane", R.drawable.ic_cat_travel),
    TRANSFERS("Arrows", R.drawable.ic_cat_transfers),
    OTHER("Dots", R.drawable.ic_cat_other),
    UNCATEGORIZED("Question mark", R.drawable.ic_cat_uncategorized),
    LABEL("Tag", R.drawable.ic_cat_label),
    HOME("House", R.drawable.ic_cat_home),
    PETS("Paw", R.drawable.ic_cat_pets),
    GIFT("Gift", R.drawable.ic_cat_gift),
    COFFEE("Cup", R.drawable.ic_cat_coffee),
    EDUCATION("Graduation cap", R.drawable.ic_cat_education),
    KIDS("Child", R.drawable.ic_cat_kids),
    FITNESS("Dumbbell", R.drawable.ic_cat_fitness),
    WORK("Briefcase", R.drawable.ic_cat_work),
    SAVINGS("Piggy bank", R.drawable.ic_cat_savings),
    GAMES("Game controller", R.drawable.ic_cat_games),
    BEAUTY("Flower", R.drawable.ic_cat_beauty),
    REPAIRS("Spanner", R.drawable.ic_cat_repairs),
    MUSIC("Music note", R.drawable.ic_cat_music),
    CLOTHES("Hanger", R.drawable.ic_cat_clothes);

    companion object {
        /** The ones offered for a category of your own. The rest belong to the built-in categories. */
        val CHOICES = entries.filter { it >= LABEL }

        private val BUILT_IN = mapOf(
            Categories.FOOD to FOOD, Categories.GROCERIES to GROCERIES, Categories.TRANSPORT to TRANSPORT,
            Categories.SHOPPING to SHOPPING, Categories.BILLS to BILLS, Categories.ENTERTAINMENT to ENTERTAINMENT,
            Categories.HEALTH to HEALTH, Categories.TRAVEL to TRAVEL, Categories.TRANSFERS to TRANSFERS,
            Categories.OTHER to OTHER,
        )

        fun of(category: String?): CategoryIcon = if (category == null) UNCATEGORIZED else BUILT_IN[category] ?: LABEL
    }
}

data class Category(val name: String, val icon: CategoryIcon = CategoryIcon.of(name))
