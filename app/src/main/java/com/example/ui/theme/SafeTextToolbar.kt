package com.example.ui.theme

import android.graphics.Rect as AndroidRect
import android.os.Build
import android.view.ActionMode
import android.view.Menu
import android.view.MenuItem
import android.view.View
import android.view.ViewTreeObserver
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.platform.LocalTextToolbar
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.TextToolbar
import androidx.compose.ui.platform.TextToolbarStatus
import kotlin.math.roundToInt

/**
 * Guards floating [ActionMode] lifecycle against double-finish and post-detach calls
 * that trigger `DecorView: Destroying unexpected ActionMode instance of TYPE_FLOATING`.
 */
class SafeTextToolbar(private val view: View) : TextToolbar {

  private var actionMode: ActionMode? = null
  private var isActionModeActive: Boolean = false
  private var rect: Rect = Rect.Zero
  private var onCopyRequested: (() -> Unit)? = null
  private var onPasteRequested: (() -> Unit)? = null
  private var onCutRequested: (() -> Unit)? = null
  private var onSelectAllRequested: (() -> Unit)? = null

  override var status: TextToolbarStatus = TextToolbarStatus.Hidden
    private set

  private val attachStateListener = object : View.OnAttachStateChangeListener {
    override fun onViewAttachedToWindow(v: View) = Unit

    override fun onViewDetachedFromWindow(v: View) {
      // DecorView destroys floating action modes on detach; drop references without calling finish()
      isActionModeActive = false
      actionMode = null
      status = TextToolbarStatus.Hidden
    }
  }

  private val windowFocusListener = ViewTreeObserver.OnWindowFocusChangeListener { hasFocus ->
    if (!hasFocus) {
      hide()
    }
  }

  private val callback2: ActionMode.Callback2 = object : ActionMode.Callback2() {
    override fun onCreateActionMode(mode: ActionMode?, menu: Menu?): Boolean {
      if (mode == null || menu == null) return false
      updateMenuItems(menu)
      return menu.size() > 0
    }

    override fun onPrepareActionMode(mode: ActionMode?, menu: Menu?): Boolean {
      if (mode == null || menu == null) return false
      updateMenuItems(menu)
      return true
    }

    override fun onActionItemClicked(mode: ActionMode?, item: MenuItem?): Boolean {
      when (item?.itemId) {
        MENU_ITEM_COPY -> onCopyRequested?.invoke()
        MENU_ITEM_PASTE -> onPasteRequested?.invoke()
        MENU_ITEM_CUT -> onCutRequested?.invoke()
        MENU_ITEM_SELECT_ALL -> onSelectAllRequested?.invoke()
        else -> return false
      }
      // Invoke hide() safely; if the action callback already called hide(), this is a no-op
      hide()
      return true
    }

    override fun onDestroyActionMode(mode: ActionMode?) {
      if (actionMode === mode || mode == null) {
        isActionModeActive = false
        actionMode = null
        status = TextToolbarStatus.Hidden
      }
    }

    override fun onGetContentRect(mode: ActionMode?, view: View?, outRect: AndroidRect?) {
      outRect?.set(
        rect.left.roundToInt(),
        rect.top.roundToInt(),
        rect.right.roundToInt(),
        rect.bottom.roundToInt()
      )
    }
  }

  fun attach() {
    view.removeOnAttachStateChangeListener(attachStateListener)
    view.addOnAttachStateChangeListener(attachStateListener)
    try {
      if (view.viewTreeObserver.isAlive) {
        view.viewTreeObserver.removeOnWindowFocusChangeListener(windowFocusListener)
        view.viewTreeObserver.addOnWindowFocusChangeListener(windowFocusListener)
      }
    } catch (_: Throwable) {
    }
  }

  fun detach() {
    hide()
    view.removeOnAttachStateChangeListener(attachStateListener)
    try {
      if (view.viewTreeObserver.isAlive) {
        view.viewTreeObserver.removeOnWindowFocusChangeListener(windowFocusListener)
      }
    } catch (_: Throwable) {
    }
  }

  override fun showMenu(
    rect: Rect,
    onCopyRequested: (() -> Unit)?,
    onPasteRequested: (() -> Unit)?,
    onCutRequested: (() -> Unit)?,
    onSelectAllRequested: (() -> Unit)?
  ) {
    this.rect = rect
    this.onCopyRequested = onCopyRequested
    this.onPasteRequested = onPasteRequested
    this.onCutRequested = onCutRequested
    this.onSelectAllRequested = onSelectAllRequested

    if (!view.isAttachedToWindow || view.windowToken == null) {
      isActionModeActive = false
      actionMode = null
      status = TextToolbarStatus.Hidden
      return
    }

    val existing = actionMode
    if (existing != null && isActionModeActive) {
      try {
        existing.invalidate()
      } catch (_: Throwable) {
        isActionModeActive = false
        actionMode = null
        status = TextToolbarStatus.Hidden
      }
      return
    }

    status = TextToolbarStatus.Shown
    isActionModeActive = true
    val started = try {
      if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
        view.startActionMode(callback2, ActionMode.TYPE_FLOATING)
      } else {
        view.startActionMode(callback2)
      }
    } catch (_: Throwable) {
      null
    }
    if (started == null) {
      isActionModeActive = false
      actionMode = null
      status = TextToolbarStatus.Hidden
    } else {
      actionMode = started
    }
  }

  override fun hide() {
    val current = actionMode
    val shouldFinish = isActionModeActive && current != null && view.isAttachedToWindow
    isActionModeActive = false
    actionMode = null
    status = TextToolbarStatus.Hidden
    if (shouldFinish) {
      try {
        current?.finish()
      } catch (_: Throwable) {
      }
    }
  }

  private fun updateMenuItems(menu: Menu) {
    menu.clear()
    var order = 0
    if (onCopyRequested != null) {
      menu.add(Menu.NONE, MENU_ITEM_COPY, order++, android.R.string.copy)
        .setShowAsAction(MenuItem.SHOW_AS_ACTION_IF_ROOM)
    }
    if (onPasteRequested != null) {
      menu.add(Menu.NONE, MENU_ITEM_PASTE, order++, android.R.string.paste)
        .setShowAsAction(MenuItem.SHOW_AS_ACTION_IF_ROOM)
    }
    if (onCutRequested != null) {
      menu.add(Menu.NONE, MENU_ITEM_CUT, order++, android.R.string.cut)
        .setShowAsAction(MenuItem.SHOW_AS_ACTION_IF_ROOM)
    }
    if (onSelectAllRequested != null) {
      menu.add(Menu.NONE, MENU_ITEM_SELECT_ALL, order, android.R.string.selectAll)
        .setShowAsAction(MenuItem.SHOW_AS_ACTION_IF_ROOM)
    }
  }

  private companion object {
    const val MENU_ITEM_COPY = 0
    const val MENU_ITEM_PASTE = 1
    const val MENU_ITEM_CUT = 2
    const val MENU_ITEM_SELECT_ALL = 3
  }
}

@Composable
fun ProvideSafeTextToolbar(content: @Composable () -> Unit) {
  val view = LocalView.current
  val safeTextToolbar = remember(view) { SafeTextToolbar(view) }

  DisposableEffect(view, safeTextToolbar) {
    safeTextToolbar.attach()
    onDispose {
      safeTextToolbar.detach()
    }
  }

  CompositionLocalProvider(LocalTextToolbar provides safeTextToolbar) {
    content()
  }
}
