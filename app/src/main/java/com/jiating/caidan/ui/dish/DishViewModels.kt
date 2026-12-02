package com.jiating.caidan.ui.dish

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.jiating.caidan.data.MealRepository
import com.jiating.caidan.domain.Dish
import com.jiating.caidan.domain.DishTaxonomy
import com.jiating.caidan.domain.Ingredient
import com.jiating.caidan.domain.Member
import com.jiating.caidan.domain.MemberCanCook
import com.jiating.caidan.domain.Quantities
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class DishListViewModel(
    private val repository: MealRepository,
) : ViewModel() {
    val dishes = repository.observeDishes().stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)
    val members = repository.observeMembers().stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    /** dishId -> 会做该菜的家人 id 集合 */
    val canCookByDish = repository.observeMemberCanCook()
        .map { rows ->
            rows.groupBy { it.dishId }.mapValues { (_, list) -> list.map { it.memberId }.toSet() }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyMap())

    fun toggleMemberCanCook(memberId: Long, dishId: Long) {
        if (memberId == 0L || dishId == 0L) return
        viewModelScope.launch {
            runCatching { repository.toggleMemberCanCook(memberId, dishId) }
        }
    }
}

data class IngredientForm(
    val key: Long,
    val name: String,
    val amount: String,
    val unit: String,
    val amountError: Boolean = false,
)

data class DishEditorState(
    val ready: Boolean = false,
    val missing: Boolean = false,
    val id: Long = 0,
    val name: String = "",
    val nameError: Boolean = false,
    val category: String = DishTaxonomy.categories.first(),
    val minutes: Int = 20,
    val servings: Int = 2,
    val tags: List<String> = emptyList(),
    val note: String = "",
    val steps: String = "",
    val ingredients: List<IngredientForm> = emptyList(),
    val baseline: String = "",
) {
    val dirty: Boolean get() = ready && !missing && snapshot() != baseline

    fun snapshot(): String = listOf(
        name.trim(),
        category,
        minutes.toString(),
        servings.toString(),
        tags.joinToString(","),
        note.trim(),
        steps.trim(),
        ingredients.joinToString(";") { "${it.name.trim()}|${it.amount.trim()}|${it.unit}" },
    ).joinToString("#")
}

sealed interface EditorEvent {
    data object Saved : EditorEvent
    data object Deleted : EditorEvent
    data object Failed : EditorEvent
}

class DishEditorViewModel(
    private val repository: MealRepository,
    private val dishId: Long,
) : ViewModel() {
    private val _state = MutableStateFlow(DishEditorState())
    val state = _state
    private val _events = MutableSharedFlow<EditorEvent>(extraBufferCapacity = 1)
    val events = _events.asSharedFlow()
    private var nextKey = 1L

    val members = repository.observeMembers()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val canCookMemberIds = repository.observeMemberCanCook()
        .map { rows -> rows.filter { it.dishId == dishId }.map { it.memberId }.toSet() }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptySet())

    init {
        viewModelScope.launch {
            if (dishId == 0L) {
                val servings = repository.currentSettings().defaultServings
                val fresh = DishEditorState(
                    ready = true,
                    servings = servings.coerceIn(1, 12),
                    ingredients = listOf(blankIngredient()),
                )
                _state.value = fresh.copy(baseline = fresh.snapshot())
            } else {
                val dish = repository.getDish(dishId)
                _state.value = if (dish == null) {
                    DishEditorState(ready = true, missing = true)
                } else {
                    dish.toForm().let { it.copy(baseline = it.snapshot()) }
                }
            }
        }
    }

    fun updateName(value: String) = _state.update { it.copy(name = value.take(40), nameError = false) }
    fun updateCategory(value: String) = _state.update { it.copy(category = value) }
    fun updateNote(value: String) = _state.update { it.copy(note = value.take(200)) }
    fun updateSteps(value: String) = _state.update { it.copy(steps = value.take(2000)) }

    fun changeMinutes(delta: Int) = _state.update {
        it.copy(minutes = (it.minutes + delta).coerceIn(5, 180))
    }

    fun changeServings(delta: Int) = _state.update {
        it.copy(servings = (it.servings + delta).coerceIn(1, 20))
    }

    fun toggleTag(tag: String) = _state.update { state ->
        val tags = if (tag in state.tags) state.tags - tag else state.tags + tag
        state.copy(tags = tags)
    }

    fun toggleMemberCanCook(memberId: Long) {
        val id = _state.value.id
        if (id == 0L || memberId == 0L) return
        viewModelScope.launch {
            runCatching { repository.toggleMemberCanCook(memberId, id) }
        }
    }

    fun addIngredient() = _state.update { it.copy(ingredients = it.ingredients + blankIngredient()) }

    fun updateIngredient(key: Long, transform: (IngredientForm) -> IngredientForm) = _state.update { state ->
        state.copy(ingredients = state.ingredients.map { if (it.key == key) transform(it) else it })
    }

    fun removeIngredient(key: Long) = _state.update { state ->
        state.copy(ingredients = state.ingredients.filterNot { it.key == key })
    }

    fun save() {
        val current = _state.value
        if (!current.ready || current.missing) return
        val name = current.name.trim()
        val ingredients = current.ingredients.map { row ->
            row.copy(amountError = !Quantities.isValidAmount(row.amount, row.unit))
        }
        if (name.isEmpty() || ingredients.any { it.amountError }) {
            _state.update { it.copy(nameError = name.isEmpty(), ingredients = ingredients) }
            return
        }
        viewModelScope.launch {
            val dish = Dish(
                id = current.id,
                name = name,
                category = current.category,
                steps = current.steps.trim(),
                timeMinutes = current.minutes,
                tags = current.tags,
                servings = current.servings,
                note = current.note.trim(),
                ingredients = ingredients.mapNotNull { row ->
                    val ingredientName = row.name.trim()
                    if (ingredientName.isEmpty()) return@mapNotNull null
                    val amount = if (row.unit == "适量" || row.amount.isBlank() || row.amount.trim() == "适量") {
                        null
                    } else {
                        Quantities.parse(row.amount)
                    }
                    Ingredient(
                        name = ingredientName,
                        amount = amount,
                        unit = if (amount == null) "适量" else row.unit,
                    )
                },
            )
            val saved = runCatching { repository.saveDish(dish) }.isSuccess
            _events.emit(if (saved) EditorEvent.Saved else EditorEvent.Failed)
        }
    }

    fun delete() {
        if (dishId == 0L) return
        viewModelScope.launch {
            val saved = runCatching { repository.deleteDish(dishId) }.isSuccess
            _events.emit(if (saved) EditorEvent.Deleted else EditorEvent.Failed)
        }
    }

    private fun blankIngredient() = IngredientForm(key = nextKey++, name = "", amount = "", unit = "克")

    private fun Dish.toForm(): DishEditorState {
        val rows = ingredients.map { ingredient ->
            IngredientForm(
                key = nextKey++,
                name = ingredient.name,
                amount = ingredient.amount?.let { Quantities.formatNumber(it) }.orEmpty(),
                unit = ingredient.unit.ifBlank { "适量" },
            )
        }
        return DishEditorState(
            ready = true,
            id = id,
            name = name,
            category = category,
            minutes = timeMinutes,
            servings = servings,
            tags = tags,
            note = note,
            steps = steps,
            ingredients = rows.ifEmpty { listOf(blankIngredient()) },
        )
    }
}
