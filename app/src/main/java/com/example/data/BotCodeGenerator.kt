package com.example.data

object BotCodeGenerator {

    fun generate(
        language: CodeLanguage,
        rules: List<BotCommandRule>,
        botUsername: String?,
        rawToken: String,
        maskToken: Boolean
    ): String {
        val safeToken = if (maskToken || rawToken.isBlank()) "YOUR_BOT_TOKEN" else rawToken.trim()
        val effectiveRules = rules.ifEmpty { BotPreferencesStore.defaultStarterRules() }
        return when (language) {
            CodeLanguage.PYTHON -> generatePython(effectiveRules, botUsername, safeToken)
            CodeLanguage.NODEJS -> generateNodeJs(effectiveRules, botUsername, safeToken)
            CodeLanguage.APPS_SCRIPT -> generateAppsScript(effectiveRules, botUsername, safeToken)
        }
    }

    fun runSteps(language: CodeLanguage): List<String> = when (language) {
        CodeLanguage.PYTHON -> listOf(
            "1. Python 3.9+ ইনস্টল করুন এবং লাইব্রেরি যোগ করুন:\npip install python-telegram-bot --upgrade",
            "2. উপরের কোডটি bot.py নামে সেভ করুন এবং BOT_TOKEN বসান।",
            "3. টার্মিনালে রান করুন:\npython bot.py"
        )
        CodeLanguage.NODEJS -> listOf(
            "1. Node.js 18+ ইনস্টল করে নতুন ফোল্ডারে চালান:\nnpm init -y && npm install telegraf",
            "2. উপরের কোডটি bot.js নামে সেভ করুন এবং BOT_TOKEN বসান।",
            "3. টার্মিনালে রান করুন:\nnode bot.js"
        )
        CodeLanguage.APPS_SCRIPT -> listOf(
            "1. script.google.com এ গিয়ে নতুন প্রজেক্ট তৈরি করুন।",
            "2. উপরের কোডটি Code.gs ফাইলে পেস্ট করুন ও Save করুন।",
            "3. Deploy > New deployment > Web app (Access: Anyone) সিলেক্ট করে URL কপি করুন।",
            "4. BotStudio-র কানেক্ট ট্যাবের Webhook সেটিংসে সেই HTTPS URL সেট করুন!"
        )
    }

    fun generateReceiverBot(
        language: CodeLanguage,
        config: ReceiverBotConfig,
        categories: List<SubmissionCategory>,
        botUsername: String?,
        rawToken: String,
        maskToken: Boolean
    ): String {
        val safeToken = if (maskToken || rawToken.isBlank()) "YOUR_BOT_TOKEN" else rawToken.trim()
        val effectiveCats = categories.ifEmpty { ReceiverBotStore.defaultCategories() }
        return when (language) {
            CodeLanguage.PYTHON -> generateReceiverPython(config, effectiveCats, botUsername, safeToken)
            CodeLanguage.NODEJS -> generateReceiverNodeJs(config, effectiveCats, botUsername, safeToken)
            CodeLanguage.APPS_SCRIPT -> generateReceiverAppsScript(config, effectiveCats, botUsername, safeToken)
        }
    }

    fun receiverRunSteps(language: CodeLanguage): List<String> = when (language) {
        CodeLanguage.PYTHON -> listOf(
            "1. Python 3.10+ ইনস্টল করে প্যাকেজ যোগ করুন:\npip install python-telegram-bot openpyxl",
            "2. কোডে BOT_TOKEN ও ADMIN_ID বসিয়ে receiver_bot.py নামে সেভ করুন।",
            "3. রান করুন:\npython receiver_bot.py\n(অ্যাডমিন /admin লিখে ক্যাটাগরি চালু বা বন্ধ করতে পারবেন)"
        )
        CodeLanguage.NODEJS -> listOf(
            "1. Node.js 18+ ফোল্ডারে চালান:\nnpm init -y && npm install telegraf axios",
            "2. কোডে BOT_TOKEN ও ADMIN_ID বসিয়ে receiver_bot.js নামে সেভ করুন।",
            "3. রান করুন:\nnode receiver_bot.js"
        )
        CodeLanguage.APPS_SCRIPT -> listOf(
            "1. একটি নতুন Google Sheet খুলে Extensions > Apps Script এ যান।",
            "2. কোড পেস্ট করে BOT_TOKEN বসান এবং Web App হিসেবে Deploy করুন।",
            "3. BotStudio-র কানেক্ট ট্যাবে Webhook URL সেট করলে সরাসরি Google Sheet-এ ডেটা সেভ হবে।"
        )
    }

    private fun generateReceiverPython(
        config: ReceiverBotConfig,
        categories: List<SubmissionCategory>,
        botUsername: String?,
        token: String
    ): String {
        val header = botUsername?.let { "# Bot: @$it (${config.botName})\n" } ?: "# ${config.botName}\n"
        val catLines = categories.joinToString(",\n    ") { cat ->
            "\"${escapeDoubleQuoted(cat.name)}\": ${if (cat.isEnabled) "True" else "False"}"
        }
        val supportEsc = escapeTripleDoubleQuoted(config.supportText)
        val helpEsc = escapeTripleDoubleQuoted(config.helpText)
        return """${header}# pip install python-telegram-bot openpyxl
import csv
import io
import os
import sqlite3
from openpyxl import load_workbook
from telegram import (
    InlineKeyboardButton,
    InlineKeyboardMarkup,
    ReplyKeyboardMarkup,
    Update,
)
from telegram.ext import (
    ApplicationBuilder,
    CallbackQueryHandler,
    CommandHandler,
    ContextTypes,
    MessageHandler,
    filters,
)

BOT_TOKEN = os.getenv("BOT_TOKEN", "${escapeDoubleQuoted(token)}")
ADMIN_ID = int(os.getenv("ADMIN_ID", "0"))  # আপনার Telegram numeric ID দিন

CATEGORIES = {
    $catLines
}

MAIN_KEYBOARD = ReplyKeyboardMarkup(
    [
        ["📤 ফাইল সাবমিট"],
        ["📊 আমার একাউন্ট", "ℹ️ হেল্প"],
        ["🆘 সাপোর্ট"],
    ],
    resize_keyboard=True,
)

conn = sqlite3.connect("submissions.db", check_same_thread=False)
conn.execute(
    "CREATE TABLE IF NOT EXISTS records (record_key TEXT PRIMARY KEY, col_b TEXT, col_c TEXT, category TEXT, user_id INTEGER)"
)
conn.execute(
    "CREATE TABLE IF NOT EXISTS user_stats (user_id INTEGER PRIMARY KEY, total INTEGER DEFAULT 0, accepted INTEGER DEFAULT 0, duplicate INTEGER DEFAULT 0)"
)
conn.commit()


async def start(update: Update, context: ContextTypes.DEFAULT_TYPE) -> None:
    await update.message.reply_text(
        "স্বাগতম! নিচের মেনু থেকে অপশন বেছে নিন।",
        reply_markup=MAIN_KEYBOARD,
    )


async def handle_menu(update: Update, context: ContextTypes.DEFAULT_TYPE) -> None:
    text = (update.message.text or "").strip()
    user = update.effective_user

    if text == "📤 ফাইল সাবমিট":
        active = [name for name, on in CATEGORIES.items() if on]
        if not active:
            await update.message.reply_text("⚠️ এখন সাবমিশন বন্ধ — অ্যাডমিন কোনো ক্যাটাগরি চালু করেনি।")
            return
        buttons = [[InlineKeyboardButton(f"📁 {name}", callback_data=f"cat:{name}")] for name in active]
        await update.message.reply_text(
            "নিচ থেকে ক্যাটাগরি সিলেক্ট করুন:",
            reply_markup=InlineKeyboardMarkup(buttons),
        )
    elif text == "📊 আমার একাউন্ট":
        row = conn.execute(
            "SELECT total, accepted, duplicate FROM user_stats WHERE user_id = ?",
            (user.id,),
        ).fetchone() or (0, 0, 0)
        uname = f"@{user.username}" if user.username else "নেই"
        await update.message.reply_text(
            f"📊 আমার একাউন্ট\n"
            f"━━━━━━━━━━━━━━\n"
            f"👤 {user.full_name} | {uname}\n"
            f"🆔 {user.id}\n"
            f"━━━━━━━━━━━━━━\n"
            f"📥 মোট সাবমিট: {row[0]}\n"
            f"✅ গৃহীত: {row[1]} | ♻️ ডুপ্লিকেট: {row[2]}"
        )
    elif text == "🆘 সাপোর্ট":
        await update.message.reply_text(""\"$supportEsc""\")
    elif text == "ℹ️ হেল্প":
        await update.message.reply_text(""\"$helpEsc""\")


async def select_category(update: Update, context: ContextTypes.DEFAULT_TYPE) -> None:
    query = update.callback_query
    await query.answer()
    data = query.data or ""
    if data.startswith("cat:"):
        cat_name = data.split(":", 1)[1]
        context.user_data["active_category"] = cat_name
        await query.edit_message_text(
            f"📁 {cat_name} সিলেক্ট হয়েছে ✅\n"
            f"📎 এখন আপনার Excel (.xlsx) বা CSV ফাইল পাঠান। (A=ID, B=নাম, C=নোট)\n"
            f"❌ /cancel"
        )
    elif data.startswith("toggle:") and query.from_user.id == ADMIN_ID:
        cat_name = data.split(":", 1)[1]
        CATEGORIES[cat_name] = not CATEGORIES.get(cat_name, False)
        await show_admin_markup(query)


async def admin_panel(update: Update, context: ContextTypes.DEFAULT_TYPE) -> None:
    if update.effective_user.id != ADMIN_ID:
        await update.message.reply_text("এই কমান্ডটি শুধু অ্যাডমিনের জন্য।")
        return
    buttons = [
        [InlineKeyboardButton(f"{'✅' if on else '⛔'} {name}", callback_data=f"toggle:{name}")]
        for name, on in CATEGORIES.items()
    ]
    await update.message.reply_text("⚙️ ক্যাটাগরি চালু/বন্ধ করুন:", reply_markup=InlineKeyboardMarkup(buttons))


async def show_admin_markup(query) -> None:
    buttons = [
        [InlineKeyboardButton(f"{'✅' if on else '⛔'} {name}", callback_data=f"toggle:{name}")]
        for name, on in CATEGORIES.items()
    ]
    await query.edit_message_reply_markup(reply_markup=InlineKeyboardMarkup(buttons))


async def cancel(update: Update, context: ContextTypes.DEFAULT_TYPE) -> None:
    context.user_data.pop("active_category", None)
    await update.message.reply_text("❌ সাবমিশন বাতিল করা হয়েছে।", reply_markup=MAIN_KEYBOARD)


async def handle_document(update: Update, context: ContextTypes.DEFAULT_TYPE) -> None:
    cat_name = context.user_data.get("active_category")
    if not cat_name:
        await update.message.reply_text("আগে “📤 ফাইল সাবমিট” থেকে ক্যাটাগরি সিলেক্ট করুন।")
        return

    doc = update.message.document
    fname = (doc.file_name or "").lower()
    if not (fname.endswith(".csv") or fname.endswith(".xlsx") or fname.endswith(".txt")):
        await update.message.reply_text("শুধু .xlsx, .csv অথবা .txt ফাইল পাঠান।")
        return

    tg_file = await doc.get_file()
    raw = await tg_file.download_as_bytearray()
    rows = []

    if fname.endswith(".xlsx"):
        wb = load_workbook(io.BytesIO(raw), read_only=True, data_only=True)
        ws = wb.active
        for r in ws.iter_rows(values_only=True):
            cols = [str(c).strip() if c is not None else "" for c in list(r)[:3]]
            if any(cols):
                rows.append(cols)
    else:
        text_stream = io.StringIO(raw.decode("utf-8-sig", errors="ignore"))
        for r in csv.reader(text_stream):
            cols = [c.strip() for c in r[:3]]
            if any(cols):
                rows.append(cols)

    total = len(rows)
    accepted = 0
    duplicates = 0
    uid = update.effective_user.id

    for r in rows:
        key = r[0].lower() if len(r) > 0 else ""
        if not key:
            continue
        col_b = r[1] if len(r) > 1 else ""
        col_c = r[2] if len(r) > 2 else ""
        cur = conn.execute(
            "INSERT OR IGNORE INTO records (record_key, col_b, col_c, category, user_id) VALUES (?, ?, ?, ?, ?)",
            (key, col_b, col_c, cat_name, uid),
        )
        if cur.rowcount == 1:
            accepted += 1
        else:
            duplicates += 1

    conn.execute(
        "INSERT INTO user_stats (user_id, total, accepted, duplicate) VALUES (?, ?, ?, ?) "
        "ON CONFLICT(user_id) DO UPDATE SET total = total + ?, accepted = accepted + ?, duplicate = duplicate + ?",
        (uid, total, accepted, duplicates, total, accepted, duplicates),
    )
    conn.commit()
    context.user_data.pop("active_category", None)

    await update.message.reply_text(
        f"📥 সাবমিশন রিপোর্ট\n"
        f"━━━━━━━━━━━━━━\n"
        f"📁 ক্যাটাগরি: {cat_name}\n"
        f"📄 মোট রো: {total}\n"
        f"✅ গৃহীত (নতুন): {accepted}\n"
        f"♻️ ডুপ্লিকেট (বাদ): {duplicates}",
        reply_markup=MAIN_KEYBOARD,
    )


async def search_record(update: Update, context: ContextTypes.DEFAULT_TYPE) -> None:
    query = " ".join(context.args).strip()
    if not query:
        await update.message.reply_text("ব্যবহার: /search <ID বা নাম>")
        return
    rows = conn.execute(
        "SELECT record_key, col_b, col_c, category FROM records WHERE lower(record_key) LIKE ? OR lower(col_b) LIKE ? LIMIT 10",
        (f"%{query.lower()}%", f"%{query.lower()}%"),
    ).fetchall()
    if not rows:
        await update.message.reply_text(f"“{query}” নামে কোনো রেকর্ড পাওয়া যায়নি (নতুন/ইউনিক)।")
        return
    lines = [f"• {r[0]} — {r[1]} [{r[3]}]" for r in rows]
    await update.message.reply_text("🔍 পাওয়া রেকর্ড:\n" + "\n".join(lines))


def main() -> None:
    app = ApplicationBuilder().token(BOT_TOKEN).build()
    app.add_handler(CommandHandler("start", start))
    app.add_handler(CommandHandler("admin", admin_panel))
    app.add_handler(CommandHandler("search", search_record))
    app.add_handler(CommandHandler("cancel", cancel))
    app.add_handler(CallbackQueryHandler(select_category))
    app.add_handler(MessageHandler(filters.Document.ALL, handle_document))
    app.add_handler(MessageHandler(filters.TEXT & ~filters.COMMAND, handle_menu))
    print("Receiver bot is running...")
    app.run_polling()


if __name__ == "__main__":
    main()
"""
    }

    private fun generateReceiverNodeJs(
        config: ReceiverBotConfig,
        categories: List<SubmissionCategory>,
        botUsername: String?,
        token: String
    ): String {
        val header = botUsername?.let { "// Bot: @$it (${config.botName})\n" } ?: "// ${config.botName}\n"
        val catLines = categories.joinToString(",\n  ") { cat ->
            "'${escapeSingleQuoted(cat.name)}': ${cat.isEnabled}"
        }
        return """${header}// npm install telegraf axios
const { Telegraf, Markup } = require('telegraf');
const axios = require('axios');

const bot = new Telegraf(process.env.BOT_TOKEN || '${escapeSingleQuoted(token)}');
const seenKeys = new Set();
const stats = new Map();
const pendingCategory = new Map();

const categories = {
  $catLines
};

const mainMenu = Markup.keyboard([
  ['📤 ফাইল সাবমিট'],
  ['📊 আমার একাউন্ট', 'ℹ️ হেল্প'],
  ['🆘 সাপোর্ট']
]).resize();

bot.start((ctx) => ctx.reply('স্বাগতম! নিচের মেনু থেকে অপশন বেছে নিন।', mainMenu));

bot.hears('📤 ফাইল সাবমিট', (ctx) => {
  const active = Object.entries(categories).filter(([, on]) => on).map(([n]) => n);
  if (active.length === 0) {
    return ctx.reply('⚠️ এখন সাবমিশন বন্ধ — অ্যাডমিন কোনো ক্যাটাগরি চালু করেনি।');
  }
  const buttons = active.map((name) => [Markup.button.callback(`📁 ${'$'}{name}`, `cat:${'$'}{name}`)]);
  return ctx.reply('ক্যাটাগরি সিলেক্ট করুন:', Markup.inlineKeyboard(buttons));
});

bot.action(/^cat:(.+)$/, async (ctx) => {
  const cat = ctx.match[1];
  pendingCategory.set(ctx.from.id, cat);
  await ctx.answerCbQuery();
  await ctx.editMessageText(`📁 ${'$'}{cat} সিলেক্ট হয়েছে ✅\n📎 এখন CSV ফাইল পাঠান (A=ID, B=নাম, C=নোট)\n❌ /cancel`);
});

bot.command('cancel', (ctx) => {
  pendingCategory.delete(ctx.from.id);
  ctx.reply('❌ বাতিল করা হয়েছে।', mainMenu);
});

bot.hears('📊 আমার একাউন্ট', (ctx) => {
  const s = stats.get(ctx.from.id) || { total: 0, accepted: 0, dup: 0 };
  ctx.reply(`📊 আমার একাউন্ট\n━━━━━━━━━━\n👤 ${'$'}{ctx.from.first_name}\n🆔 ${'$'}{ctx.from.id}\n📥 মোট: ${'$'}{s.total} | ✅ গৃহীত: ${'$'}{s.accepted} | ♻️ ডুপ্লিকেট: ${'$'}{s.dup}`);
});

bot.hears('🆘 সাপোর্ট', (ctx) => ctx.reply(`${escapeTemplateLiteral(config.supportText)}`));
bot.hears('ℹ️ হেল্প', (ctx) => ctx.reply(`${escapeTemplateLiteral(config.helpText)}`));

bot.on('document', async (ctx) => {
  const cat = pendingCategory.get(ctx.from.id);
  if (!cat) return ctx.reply('আগে ফাইল সাবমিট থেকে ক্যাটাগরি সিলেক্ট করুন।');

  const link = await ctx.telegram.getFileLink(ctx.message.document.file_id);
  const res = await axios.get(link.href, { responseType: 'text' });
  const lines = String(res.data).split(/\r?\n/).map((l) => l.trim()).filter(Boolean);

  let accepted = 0;
  let dup = 0;
  for (const line of lines) {
    const key = line.split(',')[0].trim().toLowerCase();
    if (!key) continue;
    if (seenKeys.has(key)) dup++;
    else { seenKeys.add(key); accepted++; }
  }

  const prev = stats.get(ctx.from.id) || { total: 0, accepted: 0, dup: 0 };
  stats.set(ctx.from.id, { total: prev.total + lines.length, accepted: prev.accepted + accepted, dup: prev.dup + dup });
  pendingCategory.delete(ctx.from.id);

  ctx.reply(`📥 সাবমিশন রিপোর্ট\n━━━━━━━━━━\n📁 ক্যাটাগরি: ${'$'}{cat}\n📄 মোট রো: ${'$'}{lines.length}\n✅ গৃহীত: ${'$'}{accepted}\n♻️ ডুপ্লিকেট: ${'$'}{dup}`, mainMenu);
});

bot.launch();
"""
    }

    private fun generateReceiverAppsScript(
        config: ReceiverBotConfig,
        categories: List<SubmissionCategory>,
        botUsername: String?,
        token: String
    ): String {
        val header = botUsername?.let { "// Bot: @$it (${config.botName})\n" } ?: "// ${config.botName}\n"
        val enabledList = categories.filter { it.isEnabled }.joinToString(", ") { "\"${escapeDoubleQuoted(it.name)}\"" }
        return """${header}// Google Apps Script: Save unique Telegram CSV rows directly to Google Sheets
const BOT_TOKEN = "${escapeDoubleQuoted(token)}";
const API_URL = "https://api.telegram.org/bot" + BOT_TOKEN;
const ACTIVE_CATEGORIES = [$enabledList];

function doPost(e) {
  const update = JSON.parse(e.postData.contents);
  const msg = update.message;
  if (!msg) return;

  const chatId = msg.chat.id;
  if (msg.text === "/start") {
    sendMenu(chatId, "স্বাগতম! নিচের মেনু থেকে অপশন বেছে নিন।");
  } else if (msg.text === "📤 ফাইল সাবমিট") {
    if (ACTIVE_CATEGORIES.length === 0) {
      sendMenu(chatId, "⚠️ এখন সাবমিশন বন্ধ — অ্যাডমিন কোনো ক্যাটাগরি চালু করেনি।");
    } else {
      sendMenu(chatId, "চালু ক্যাটাগরি: " + ACTIVE_CATEGORIES.join(", ") + "\n📎 এখন আপনার CSV ফাইল পাঠান।");
    }
  } else if (msg.text === "ℹ️ হেল্প") {
    sendMenu(chatId, "${escapeDoubleQuoted(config.helpText).replace("\n", "\\n")}");
  } else if (msg.text === "🆘 সাপোর্ট") {
    sendMenu(chatId, "${escapeDoubleQuoted(config.supportText).replace("\n", "\\n")}");
  } else if (msg.document) {
    processCsvDocument(chatId, msg.document.file_id);
  }
}

function processCsvDocument(chatId, fileId) {
  const meta = JSON.parse(UrlFetchApp.fetch(API_URL + "/getFile?file_id=" + fileId).getContentText());
  const fileUrl = "https://api.telegram.org/file/bot" + BOT_TOKEN + "/" + meta.result.file_path;
  const csvText = UrlFetchApp.fetch(fileUrl).getContentText();
  const rows = Utilities.parseCsv(csvText);

  const sheet = SpreadsheetApp.getActiveSpreadsheet().getActiveSheet();
  const existing = new Set(sheet.getDataRange().getValues().map(r => String(r[0]).trim().toLowerCase()));

  let accepted = 0, dup = 0;
  rows.forEach(r => {
    const key = String(r[0] || "").trim().toLowerCase();
    if (!key) return;
    if (existing.has(key)) { dup++; }
    else { existing.add(key); sheet.appendRow([r[0], r[1] || "", r[2] || "", new Date()]); accepted++; }
  });

  sendMenu(chatId, "📥 সাবমিশন রিপোর্ট\n📄 মোট রো: " + rows.length + "\n✅ গৃহীত: " + accepted + "\n♻️ ডুপ্লিকেট: " + dup);
}

function sendMenu(chatId, text) {
  UrlFetchApp.fetch(API_URL + "/sendMessage", {
    method: "post",
    contentType: "application/json",
    payload: JSON.stringify({
      chat_id: chatId,
      text: text,
      reply_markup: {
        keyboard: [["📤 ফাইল সাবমিট"], ["ℹ️ হেল্প", "🆘 সাপোর্ট"]],
        resize_keyboard: true
      }
    })
  });
}
"""
    }

    private fun generatePython(
        rules: List<BotCommandRule>,
        botUsername: String?,
        token: String
    ): String {
        val header = botUsername?.let { "# Bot: @$it\n" } ?: ""
        val needsButtons = rules.any { it.buttonLabel.isNotBlank() && it.buttonUrl.isNotBlank() }
        val importMarkup = if (needsButtons) {
            "from telegram import InlineKeyboardButton, InlineKeyboardMarkup, Update\n"
        } else {
            "from telegram import Update\n"
        }

        val handlers = rules.joinToString("\n\n") { rule ->
            val fnName = sanitizeIdentifier(rule.command)
            val escapedReply = escapeTripleDoubleQuoted(rule.replyText)
            if (rule.buttonLabel.isNotBlank() && rule.buttonUrl.isNotBlank()) {
                val lbl = escapeDoubleQuoted(rule.buttonLabel)
                val url = escapeDoubleQuoted(rule.buttonUrl)
                """async def cmd_$fnName(update: Update, context: ContextTypes.DEFAULT_TYPE) -> None:
    keyboard = [[InlineKeyboardButton("$lbl", url="$url")]]
    await update.message.reply_text(
        ""${'"'}$escapedReply""${'"'},
        reply_markup=InlineKeyboardMarkup(keyboard),
    )"""
            } else {
                """async def cmd_$fnName(update: Update, context: ContextTypes.DEFAULT_TYPE) -> None:
    await update.message.reply_text(""\"$escapedReply""\")"""
            }
        }

        val registrations = rules.joinToString("\n") { rule ->
            val fnName = sanitizeIdentifier(rule.command)
            """    app.add_handler(CommandHandler("${rule.command}", cmd_$fnName))"""
        }

        return """${header}# pip install python-telegram-bot --upgrade
import os
${importMarkup}from telegram.ext import ApplicationBuilder, CommandHandler, ContextTypes

BOT_TOKEN = os.getenv("BOT_TOKEN", "${escapeDoubleQuoted(token)}")


$handlers


def main() -> None:
    app = ApplicationBuilder().token(BOT_TOKEN).build()
$registrations
    print("Bot is running...")
    app.run_polling()


if __name__ == "__main__":
    main()
"""
    }

    private fun generateNodeJs(
        rules: List<BotCommandRule>,
        botUsername: String?,
        token: String
    ): String {
        val header = botUsername?.let { "// Bot: @$it\n" } ?: ""
        val needsButtons = rules.any { it.buttonLabel.isNotBlank() && it.buttonUrl.isNotBlank() }
        val importLine = if (needsButtons) {
            "const { Telegraf, Markup } = require('telegraf');"
        } else {
            "const { Telegraf } = require('telegraf');"
        }

        val handlers = rules.joinToString("\n\n") { rule ->
            val reply = escapeTemplateLiteral(rule.replyText)
            if (rule.buttonLabel.isNotBlank() && rule.buttonUrl.isNotBlank()) {
                val lbl = escapeSingleQuoted(rule.buttonLabel)
                val url = escapeSingleQuoted(rule.buttonUrl)
                """bot.command('${rule.command}', (ctx) =>
  ctx.reply(
    `$reply`,
    Markup.inlineKeyboard([Markup.button.url('$lbl', '$url')])
  )
);"""
            } else {
                """bot.command('${rule.command}', (ctx) => {
  ctx.reply(`$reply`);
});"""
            }
        }

        return """${header}// npm install telegraf
$importLine

const token = process.env.BOT_TOKEN || '${escapeSingleQuoted(token)}';
const bot = new Telegraf(token);

$handlers

bot.launch().then(() => console.log('Bot is running...'));

process.once('SIGINT', () => bot.stop('SIGINT'));
process.once('SIGTERM', () => bot.stop('SIGTERM'));
"""
    }

    private fun generateAppsScript(
        rules: List<BotCommandRule>,
        botUsername: String?,
        token: String
    ): String {
        val header = botUsername?.let { "// Bot: @$it\n" } ?: ""
        val cases = rules.joinToString("\n") { rule ->
            val reply = escapeDoubleQuoted(rule.replyText).replace("\n", "\\n")
            if (rule.buttonLabel.isNotBlank() && rule.buttonUrl.isNotBlank()) {
                val lbl = escapeDoubleQuoted(rule.buttonLabel)
                val url = escapeDoubleQuoted(rule.buttonUrl)
                """    case '/${rule.command}':
      sendMessage(chatId, "$reply", {
        inline_keyboard: [[{ text: "$lbl", url: "$url" }]]
      });
      break;"""
            } else {
                """    case '/${rule.command}':
      sendMessage(chatId, "$reply");
      break;"""
            }
        }

        return """${header}// Google Apps Script (Free Serverless Telegram Webhook)
const BOT_TOKEN = "${escapeDoubleQuoted(token)}";
const API_URL = "https://api.telegram.org/bot" + BOT_TOKEN;

function doPost(e) {
  const data = JSON.parse(e.postData.contents);
  const msg = data.message;
  if (!msg || !msg.text) return;

  const chatId = msg.chat.id;
  const cmd = msg.text.trim().split(" ")[0].split("@")[0].toLowerCase();

  switch (cmd) {
$cases
    default:
      sendMessage(chatId, "দুঃখিত, কমান্ডটি চিনতে পারিনি। /help লিখে দেখুন।");
  }
}

function sendMessage(chatId, text, replyMarkup) {
  const payload = { chat_id: chatId, text: text };
  if (replyMarkup) payload.reply_markup = replyMarkup;

  UrlFetchApp.fetch(API_URL + "/sendMessage", {
    method: "post",
    contentType: "application/json",
    payload: JSON.stringify(payload)
  });
}
"""
    }

    private fun sanitizeIdentifier(cmd: String): String {
        val cleaned = cmd.lowercase().replace(Regex("[^a-z0-9_]"), "_")
        return if (cleaned.firstOrNull()?.isDigit() == true) "c_$cleaned" else cleaned.ifEmpty { "custom" }
    }

    private fun escapeDoubleQuoted(s: String): String =
        s.replace("\\", "\\\\").replace("\"", "\\\"").replace("\r", "")

    private fun escapeTripleDoubleQuoted(s: String): String =
        s.replace("\\", "\\\\").replace("\"\"\"", "\\\"\\\"\\\"").replace("\r", "")

    private fun escapeSingleQuoted(s: String): String =
        s.replace("\\", "\\\\").replace("'", "\\'").replace("\r", "")

    private fun escapeTemplateLiteral(s: String): String =
        s.replace("\\", "\\\\").replace("`", "\\`").replace("\${", "\\\${").replace("\r", "")
}
