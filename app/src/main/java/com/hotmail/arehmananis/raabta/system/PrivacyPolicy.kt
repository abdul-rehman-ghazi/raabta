package com.hotmail.arehmananis.raabta.system

import android.content.Intent
import android.net.Uri

const val PRIVACY_POLICY_URL = "https://abdul-rehman-ghazi.github.io/raabta/privacy/"

fun privacyPolicyIntent(): Intent = Intent(Intent.ACTION_VIEW, Uri.parse(PRIVACY_POLICY_URL))
