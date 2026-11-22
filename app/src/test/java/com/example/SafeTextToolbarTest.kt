package com.example

import android.app.Activity
import android.view.ActionMode
import android.view.Menu
import android.view.MenuInflater
import android.view.View
import android.widget.FrameLayout
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.platform.TextToolbarStatus
import com.example.ui.theme.SafeTextToolbar
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class SafeTextToolbarTest {

  private class FakeActionMode(
    private val callback: ActionMode.Callback,
    private val onFinish: () -> Unit
  ) : ActionMode() {
    var finishCount = 0
    override fun setTitle(title: CharSequence?) {}
    override fun setTitle(resId: Int) {}
    override fun setSubtitle(subtitle: CharSequence?) {}
    override fun setSubtitle(resId: Int) {}
    override fun setCustomView(view: View?) {}
    override fun invalidate() {}
    override fun finish() {
      finishCount++
      callback.onDestroyActionMode(this)
      onFinish()
    }
    override fun getMenu(): Menu? = null
    override fun getTitle(): CharSequence? = null
    override fun getSubtitle(): CharSequence? = null
    override fun getCustomView(): View? = null
    override fun getMenuInflater(): MenuInflater? = null
  }

  @Test
  fun `hide called twice never finishes FloatingActionMode more than once`() {
    val controller = Robolectric.buildActivity(Activity::class.java).setup()
    val activity = controller.get()
    var lastMode: FakeActionMode? = null
    val view = object : FrameLayout(activity) {
      override fun startActionMode(callback: ActionMode.Callback, type: Int): ActionMode {
        return FakeActionMode(callback) {}.also { lastMode = it }
      }
    }
    activity.setContentView(view)

    val toolbar = SafeTextToolbar(view)
    toolbar.attach()
    toolbar.showMenu(Rect(0f, 0f, 50f, 50f), onCopyRequested = {})

    assertEquals(TextToolbarStatus.Shown, toolbar.status)
    toolbar.hide()
    toolbar.hide()

    assertEquals(TextToolbarStatus.Hidden, toolbar.status)
    assertEquals(1, lastMode?.finishCount)
    toolbar.detach()
  }

  @Test
  fun `hide after system onDestroyActionMode does not call finish again`() {
    val controller = Robolectric.buildActivity(Activity::class.java).setup()
    val activity = controller.get()
    var lastMode: FakeActionMode? = null
    var capturedCallback: ActionMode.Callback? = null
    val view = object : FrameLayout(activity) {
      override fun startActionMode(callback: ActionMode.Callback, type: Int): ActionMode {
        capturedCallback = callback
        return FakeActionMode(callback) {}.also { lastMode = it }
      }
    }
    activity.setContentView(view)

    val toolbar = SafeTextToolbar(view)
    toolbar.attach()
    toolbar.showMenu(Rect(0f, 0f, 50f, 50f), onPasteRequested = {})

    // Simulate DecorView already destroying the FloatingActionMode
    capturedCallback?.onDestroyActionMode(lastMode)
    toolbar.hide()

    assertEquals(TextToolbarStatus.Hidden, toolbar.status)
    assertEquals(0, lastMode?.finishCount)
    toolbar.detach()
  }

  @Test
  fun `showMenu on detached view does not start an ActionMode`() {
    val controller = Robolectric.buildActivity(Activity::class.java).setup()
    val activity = controller.get()
    var startedCount = 0
    val view = object : FrameLayout(activity) {
      override fun startActionMode(callback: ActionMode.Callback, type: Int): ActionMode? {
        startedCount++
        return null
      }
    }

    val toolbar = SafeTextToolbar(view)
    toolbar.showMenu(Rect(0f, 0f, 50f, 50f), onCopyRequested = {})

    assertEquals(0, startedCount)
    assertEquals(TextToolbarStatus.Hidden, toolbar.status)
  }

  @Test
  fun `detach after window removal does not call finish on destroyed mode`() {
    val controller = Robolectric.buildActivity(Activity::class.java).setup()
    val activity = controller.get()
    var lastMode: FakeActionMode? = null
    val root = FrameLayout(activity)
    val view = object : FrameLayout(activity) {
      override fun startActionMode(callback: ActionMode.Callback, type: Int): ActionMode {
        return FakeActionMode(callback) {}.also { lastMode = it }
      }
    }
    root.addView(view)
    activity.setContentView(root)

    val toolbar = SafeTextToolbar(view)
    toolbar.attach()
    toolbar.showMenu(Rect(0f, 0f, 50f, 50f), onSelectAllRequested = {})

    // Removing the view triggers onViewDetachedFromWindow
    root.removeView(view)
    toolbar.detach()

    assertEquals(TextToolbarStatus.Hidden, toolbar.status)
    assertEquals(0, lastMode?.finishCount)
  }
}
