package vn.tomau.kids.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import vn.tomau.kids.data.AppLanguage
import vn.tomau.kids.data.primary
import vn.tomau.kids.ui.theme.KidColors
import kotlin.random.Random

@Composable
fun ParentalGateDialog(
    language: AppLanguage,
    onSuccess: () -> Unit,
    onDismiss: () -> Unit
) {
    var seed by remember { mutableIntStateOf(0) }
    val challenge = remember(seed) {
        val useMultiply = seed % 2 == 1
        val (prompt, answer) = if (useMultiply) {
            val a = Random.nextInt(4, 10)
            val b = Random.nextInt(3, 10)
            "$a × $b = ?" to (a * b)
        } else {
            val a = Random.nextInt(12, 29)
            val b = Random.nextInt(7, 19)
            "$a + $b = ?" to (a + b)
        }
        val choices = buildSet {
            add(answer)
            var guard = 0
            while (size < 4 && guard < 40) {
                guard++
                val delta = listOf(-4, -3, -2, -1, 1, 2, 3, 4, 10, -10).random()
                val candidate = (answer + delta).coerceAtLeast(1)
                add(candidate)
            }
            var fallback = answer + 1
            while (size < 4) {
                add(fallback++)
            }
        }.shuffled()
        Triple(prompt, answer, choices)
    }
    var wrongHint by remember { mutableStateOf(false) }

    Dialog(onDismissRequest = onDismiss) {
        Card(
            shape = RoundedCornerShape(28.dp),
            colors = CardDefaults.cardColors(containerColor = KidColors.CardWhite),
            elevation = CardDefaults.cardElevation(defaultElevation = 8.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = language.primary("Góc Phụ Huynh", "For Grown-Ups"),
                    style = MaterialTheme.typography.headlineMedium,
                    color = KidColors.InkSlate,
                    textAlign = TextAlign.Center
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = language.primary(
                        "Hãy nhờ ba mẹ giải phép tính nhỏ nhé:",
                        "Ask a parent to solve this quick math check:"
                    ),
                    style = MaterialTheme.typography.bodyMedium,
                    textAlign = TextAlign.Center
                )
                Spacer(modifier = Modifier.height(18.dp))
                Text(
                    text = challenge.first,
                    fontSize = 36.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = KidColors.Sky
                )
                Spacer(modifier = Modifier.height(18.dp))

                val options = challenge.third
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    options.take(2).forEach { opt ->
                        Button(
                            onClick = {
                                if (opt == challenge.second) {
                                    onSuccess()
                                } else {
                                    wrongHint = true
                                    seed++
                                }
                            },
                            modifier = Modifier
                                .weight(1f)
                                .height(56.dp),
                            shape = RoundedCornerShape(18.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = KidColors.SoftMint)
                        ) {
                            Text(
                                text = opt.toString(),
                                fontSize = 22.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = KidColors.InkSlate
                            )
                        }
                    }
                }
                Spacer(modifier = Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    options.drop(2).forEach { opt ->
                        Button(
                            onClick = {
                                if (opt == challenge.second) {
                                    onSuccess()
                                } else {
                                    wrongHint = true
                                    seed++
                                }
                            },
                            modifier = Modifier
                                .weight(1f)
                                .height(56.dp),
                            shape = RoundedCornerShape(18.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = KidColors.SoftYellow)
                        ) {
                            Text(
                                text = opt.toString(),
                                fontSize = 22.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = KidColors.InkSlate
                            )
                        }
                    }
                }

                if (wrongHint) {
                    Spacer(modifier = Modifier.height(12.dp))
                    Text(
                        text = language.primary("Chưa đúng rồi, thử lại nhé!", "Not quite, try again!"),
                        style = MaterialTheme.typography.bodyMedium,
                        color = KidColors.Coral
                    )
                }

                Spacer(modifier = Modifier.height(14.dp))
                OutlinedButton(
                    onClick = onDismiss,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth().height(48.dp)
                ) {
                    Text(
                        text = language.primary("Đóng", "Cancel"),
                        color = KidColors.InkSlate
                    )
                }
            }
        }
    }
}
