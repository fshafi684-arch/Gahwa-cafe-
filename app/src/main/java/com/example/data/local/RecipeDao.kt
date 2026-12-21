package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface RecipeDao {
  @Query("SELECT * FROM recipes WHERE menu_item_id = :menuItemId")
  suspend fun getRecipesForMenuItem(menuItemId: String): List<RecipeEntity>

  @Query("SELECT * FROM recipes")
  suspend fun getAllRecipes(): List<RecipeEntity>

  @Query("SELECT * FROM recipes")
  fun getAllRecipesFlow(): Flow<List<RecipeEntity>>

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insertRecipes(recipes: List<RecipeEntity>)

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insertRecipe(recipe: RecipeEntity)

  @Query("DELETE FROM recipes WHERE menu_item_id = :menuItemId")
  suspend fun deleteRecipesForMenuItem(menuItemId: String)

  @Query("DELETE FROM recipes WHERE menu_item_id = :menuItemId AND inventory_item_name = :ingredientName")
  suspend fun deleteRecipe(menuItemId: String, ingredientName: String)

  @Query("UPDATE recipes SET inventory_item_name = :newName WHERE inventory_item_name = :oldName")
  suspend fun updateIngredientName(oldName: String, newName: String)

  @Query("DELETE FROM recipes WHERE LOWER(TRIM(inventory_item_name)) = LOWER(TRIM(:ingredientName))")
  suspend fun deleteRecipesForIngredient(ingredientName: String)

  @Query("DELETE FROM recipes")
  suspend fun clearAll()
}
