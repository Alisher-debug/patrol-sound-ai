package uz.patrol.soundai

import android.app.Application
import uz.patrol.soundai.notifications.NotificationHelper

class PatrolApp : Application() {
    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
        NotificationHelper.createChannels(this)
    }
}
