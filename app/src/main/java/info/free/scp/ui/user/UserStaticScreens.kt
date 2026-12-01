package info.free.scp.ui.user

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import info.free.scp.R
import info.free.scp.components.CommonTopBar
import info.free.scp.ui.MainTheme
import info.free.scp.util.ThemeUtil

@Composable
fun DonationScreen(
    onBackPressed: () -> Unit,
    onOpenAfdian: () -> Unit,
    onOpenMianbaoduo: () -> Unit
) {
    Scaffold(
        topBar = {
            CommonTopBar(
                title = stringResource(R.string.donation),
                onBackPressed = onBackPressed
            )
        },
        containerColor = Color(ThemeUtil.containerBg)
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 64.dp, vertical = 64.dp)
        ) {
            Button(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(64.dp),
                shape = RoundedCornerShape(32.dp),
                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF8A62DC)),
                onClick = onOpenAfdian,
                contentPadding = PaddingValues(horizontal = 16.dp)
            ) {
                Text(
                    text = stringResource(R.string.go_afdian),
                    color = Color.White,
                    fontSize = 20.sp
                )
            }
            Spacer(Modifier.height(32.dp))
            Button(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(64.dp),
                shape = RoundedCornerShape(32.dp),
                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFFED04D)),
                onClick = onOpenMianbaoduo,
                contentPadding = PaddingValues(horizontal = 16.dp)
            ) {
                Text(
                    text = stringResource(R.string.go_mianbaoduo),
                    color = Color(0xFF1A1C1A),
                    fontSize = 20.sp
                )
            }
            Spacer(Modifier.height(30.dp))
            Text(
                text = stringResource(R.string.donation_introduction),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                fontSize = 14.sp
            )
        }
    }
}

@Composable
fun DonationQrScreen(
    selectedPayType: Int,
    onPayTypeSelected: (Int) -> Unit,
    onBackPressed: () -> Unit,
    onDonate: () -> Unit
) {
    val qrRes = if (selectedPayType == 0) {
        R.drawable.img_donation_wechat
    } else {
        R.drawable.img_donation_alipay
    }
    Scaffold(
        topBar = {
            CommonTopBar(
                title = stringResource(R.string.donation),
                onBackPressed = onBackPressed
            )
        },
        containerColor = Color(ThemeUtil.containerBg)
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 27.dp, vertical = 32.dp)
        ) {
            Image(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(1f)
                    .padding(horizontal = 37.dp),
                painter = painterResource(qrRes),
                contentDescription = stringResource(R.string.app_name)
            )
            Spacer(Modifier.height(24.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly
            ) {
                QrTypeButton(
                    text = stringResource(R.string.wechat_qr),
                    selected = selectedPayType == 0,
                    onClick = { onPayTypeSelected(0) }
                )
                QrTypeButton(
                    text = stringResource(R.string.alipay_qr),
                    selected = selectedPayType == 1,
                    onClick = { onPayTypeSelected(1) }
                )
            }
            Spacer(Modifier.height(30.dp))
            Text(
                modifier = Modifier.fillMaxWidth(),
                text = stringResource(R.string.donation_introduction),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                fontSize = 14.sp
            )
            Spacer(Modifier.height(60.dp))
            Button(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp),
                shape = RoundedCornerShape(27.dp),
                onClick = onDonate,
                contentPadding = PaddingValues(horizontal = 16.dp)
            ) {
                Text(
                    text = stringResource(R.string.donation_notice),
                    fontSize = 18.sp
                )
            }
        }
    }
}

@Composable
private fun QrTypeButton(
    text: String,
    selected: Boolean,
    onClick: () -> Unit
) {
    TextButton(
        modifier = Modifier.size(width = 96.dp, height = 44.dp),
        onClick = onClick
    ) {
        Text(
            text = text,
            color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
            fontSize = 16.sp
        )
    }
}

@Preview(showBackground = true)
@Composable
private fun DonationScreenPreview() {
    MainTheme {
        DonationScreen(
            onBackPressed = {},
            onOpenAfdian = {},
            onOpenMianbaoduo = {}
        )
    }
}

@Preview(showBackground = true)
@Composable
private fun DonationQrScreenPreview() {
    MainTheme {
        DonationQrScreen(
            selectedPayType = 0,
            onPayTypeSelected = {},
            onBackPressed = {},
            onDonate = {}
        )
    }
}
