package com.hfut.schedule.ui.screen.home.search.function.school.alumni

import androidx.compose.foundation.clickable
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import com.hfut.schedule.logic.util.sys.Starter
import com.hfut.schedule.network.api.model.Constant
import com.hfut.schedule.ui.component.container.TransplantListItem
import com.xah.common.logic.util.EMPTY_STRING
import com.xah.common.ui.component.text.ScrollText
import com.xah.common.ui.res.Drawables
import com.xah.common.ui.res.Strings
import com.xah.common.ui.res.painterResource
import com.xah.common.ui.res.stringOf
import kotlinx.coroutines.launch

@Composable
fun Alumni() {
    val scope = rememberCoroutineScope()
    val title = stringOf(Strings.navigation_label_alumni)
    TransplantListItem(
        headlineContent = { ScrollText(text = title) },
        leadingContent = { Icon(painter = painterResource(id = Drawables.person_book), contentDescription = EMPTY_STRING) },
        modifier = Modifier.clickable {
            scope.launch {
                Starter.startWebUrlInner(Constant.ALUMNI_URL, title, icon = Drawables.person_book)
            }
        }
    )
}
