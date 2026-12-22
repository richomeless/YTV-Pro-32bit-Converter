.class public final Ldev/google/ytvclib/utils/C;
.super Ljava/lang/Object;
.source "C.java"


# static fields
.field private static final CONST:[B

.field public static final a:Ldev/google/ytvclib/utils/C;


# direct methods
.method static constructor <clinit>()V
    .locals 1

    .line 13
    new-instance v0, Ldev/google/ytvclib/utils/C;

    invoke-direct {v0}, Ldev/google/ytvclib/utils/C;-><init>()V

    sput-object v0, Ldev/google/ytvclib/utils/C;->a:Ldev/google/ytvclib/utils/C;

    .line 15
    const/16 v0, 0x10

    new-array v0, v0, [B

    fill-array-data v0, :array_0

    sput-object v0, Ldev/google/ytvclib/utils/C;->CONST:[B

    return-void

    nop

    :array_0
    .array-data 1
        0x63t
        0x21t
        0x78t
        0x5at
        0x6at
        0x2bt
        0x4et
        0x39t
        0x26t
        0x47t
        0x40t
        0x45t
        0x76t
        0x40t
        0x76t
        0x77t
    .end array-data
.end method

.method private constructor <init>()V
    .locals 0

    .line 19
    invoke-direct {p0}, Ljava/lang/Object;-><init>()V

    .line 20
    return-void
.end method

.method private static b64DecodeNative(Ljava/lang/String;)[B
    .locals 11

    .line 65
    invoke-virtual {p0}, Ljava/lang/String;->length()I

    move-result v0

    .line 66
    const/4 v1, 0x0

    if-nez v0, :cond_0

    .line 67
    new-array p0, v1, [B

    return-object p0

    .line 69
    :cond_0
    div-int/lit8 v2, v0, 0x4

    add-int/lit8 v2, v2, 0x1

    mul-int/lit8 v2, v2, 0x3

    new-array v2, v2, [B

    .line 70
    nop

    .line 71
    move v3, v1

    move v4, v3

    :goto_0
    if-ge v3, v0, :cond_5

    .line 72
    invoke-static {p0, v3}, Ldev/google/ytvclib/utils/C;->charAt(Ljava/lang/String;I)C

    move-result v5

    invoke-static {v5}, Ldev/google/ytvclib/utils/C;->val(C)I

    move-result v5

    .line 73
    add-int/lit8 v6, v3, 0x1

    invoke-static {p0, v6}, Ldev/google/ytvclib/utils/C;->charAt(Ljava/lang/String;I)C

    move-result v6

    invoke-static {v6}, Ldev/google/ytvclib/utils/C;->val(C)I

    move-result v6

    .line 74
    add-int/lit8 v7, v4, 0x1

    shl-int/lit8 v5, v5, 0x2

    shr-int/lit8 v8, v6, 0x4

    or-int/2addr v5, v8

    int-to-byte v5, v5

    aput-byte v5, v2, v4

    .line 75
    add-int/lit8 v4, v3, 0x2

    invoke-static {p0, v4}, Ldev/google/ytvclib/utils/C;->charAt(Ljava/lang/String;I)C

    move-result v4

    .line 76
    const/16 v5, 0x3d

    if-eq v4, v5, :cond_4

    const/16 v8, 0x2e

    if-ne v4, v8, :cond_1

    .line 77
    goto :goto_2

    .line 79
    :cond_1
    invoke-static {v4}, Ldev/google/ytvclib/utils/C;->val(C)I

    move-result v4

    .line 80
    add-int/lit8 v9, v7, 0x1

    and-int/lit8 v6, v6, 0xf

    shl-int/lit8 v6, v6, 0x4

    shr-int/lit8 v10, v4, 0x2

    or-int/2addr v6, v10

    int-to-byte v6, v6

    aput-byte v6, v2, v7

    .line 81
    add-int/lit8 v6, v3, 0x3

    invoke-static {p0, v6}, Ldev/google/ytvclib/utils/C;->charAt(Ljava/lang/String;I)C

    move-result v6

    .line 82
    if-eq v6, v5, :cond_3

    if-ne v6, v8, :cond_2

    .line 83
    goto :goto_1

    .line 85
    :cond_2
    invoke-static {v6}, Ldev/google/ytvclib/utils/C;->val(C)I

    move-result v5

    .line 86
    add-int/lit8 v6, v9, 0x1

    and-int/lit8 v4, v4, 0x3

    shl-int/lit8 v4, v4, 0x6

    or-int/2addr v4, v5

    int-to-byte v4, v4

    aput-byte v4, v2, v9

    move v4, v6

    goto :goto_3

    .line 71
    :cond_3
    :goto_1
    move v4, v9

    goto :goto_3

    :cond_4
    :goto_2
    move v4, v7

    :goto_3
    add-int/lit8 v3, v3, 0x4

    goto :goto_0

    .line 88
    :cond_5
    new-array p0, v4, [B

    .line 89
    invoke-static {v2, v1, p0, v1, v4}, Ljava/lang/System;->arraycopy(Ljava/lang/Object;ILjava/lang/Object;II)V

    .line 90
    return-object p0
.end method

.method private static charAt(Ljava/lang/String;I)C
    .locals 1

    .line 94
    invoke-virtual {p0}, Ljava/lang/String;->length()I

    move-result v0

    if-ge p1, v0, :cond_0

    invoke-virtual {p0, p1}, Ljava/lang/String;->charAt(I)C

    move-result p0

    goto :goto_0

    :cond_0
    const/4 p0, 0x0

    :goto_0
    return p0
.end method

.method private static crpt([B[B)[B
    .locals 5

    .line 51
    sget-object v0, Ldev/google/ytvclib/utils/C;->CONST:[B

    array-length v0, v0

    array-length v1, p1

    add-int/2addr v0, v1

    .line 52
    array-length v1, p0

    new-array v1, v1, [B

    .line 53
    const/4 v2, 0x0

    :goto_0
    array-length v3, p0

    if-ge v2, v3, :cond_1

    .line 54
    rem-int v3, v2, v0

    .line 55
    sget-object v4, Ldev/google/ytvclib/utils/C;->CONST:[B

    array-length v4, v4

    if-ge v3, v4, :cond_0

    sget-object v4, Ldev/google/ytvclib/utils/C;->CONST:[B

    aget-byte v3, v4, v3

    goto :goto_1

    :cond_0
    sget-object v4, Ldev/google/ytvclib/utils/C;->CONST:[B

    array-length v4, v4

    sub-int/2addr v3, v4

    aget-byte v3, p1, v3

    .line 56
    :goto_1
    aget-byte v4, p0, v2

    xor-int/2addr v3, v4

    int-to-byte v3, v3

    aput-byte v3, v1, v2

    .line 53
    add-int/lit8 v2, v2, 0x1

    goto :goto_0

    .line 58
    :cond_1
    return-object v1
.end method

.method private static mutf8(Ljava/lang/String;)[B
    .locals 10

    .line 108
    invoke-virtual {p0}, Ljava/lang/String;->length()I

    move-result v0

    .line 109
    nop

    .line 110
    const/4 v1, 0x0

    move v2, v1

    move v3, v2

    :goto_0
    const/16 v4, 0x7f

    const/16 v5, 0x7ff

    const/4 v6, 0x1

    if-ge v2, v0, :cond_2

    .line 111
    invoke-virtual {p0, v2}, Ljava/lang/String;->charAt(I)C

    move-result v7

    .line 112
    if-lt v7, v6, :cond_0

    if-gt v7, v4, :cond_0

    goto :goto_1

    :cond_0
    if-gt v7, v5, :cond_1

    const/4 v6, 0x2

    goto :goto_1

    :cond_1
    const/4 v6, 0x3

    :goto_1
    add-int/2addr v3, v6

    .line 110
    add-int/lit8 v2, v2, 0x1

    goto :goto_0

    .line 114
    :cond_2
    new-array v2, v3, [B

    .line 115
    nop

    .line 116
    move v3, v1

    :goto_2
    if-ge v1, v0, :cond_5

    .line 117
    invoke-virtual {p0, v1}, Ljava/lang/String;->charAt(I)C

    move-result v7

    .line 118
    if-lt v7, v6, :cond_3

    if-gt v7, v4, :cond_3

    .line 119
    add-int/lit8 v8, v3, 0x1

    int-to-byte v7, v7

    aput-byte v7, v2, v3

    move v3, v8

    goto :goto_3

    .line 120
    :cond_3
    if-gt v7, v5, :cond_4

    .line 121
    add-int/lit8 v8, v3, 0x1

    shr-int/lit8 v9, v7, 0x6

    or-int/lit16 v9, v9, 0xc0

    int-to-byte v9, v9

    aput-byte v9, v2, v3

    .line 122
    add-int/lit8 v3, v8, 0x1

    and-int/lit8 v7, v7, 0x3f

    or-int/lit16 v7, v7, 0x80

    int-to-byte v7, v7

    aput-byte v7, v2, v8

    goto :goto_3

    .line 124
    :cond_4
    add-int/lit8 v8, v3, 0x1

    shr-int/lit8 v9, v7, 0xc

    or-int/lit16 v9, v9, 0xe0

    int-to-byte v9, v9

    aput-byte v9, v2, v3

    .line 125
    add-int/lit8 v3, v8, 0x1

    shr-int/lit8 v9, v7, 0x6

    and-int/lit8 v9, v9, 0x3f

    or-int/lit16 v9, v9, 0x80

    int-to-byte v9, v9

    aput-byte v9, v2, v8

    .line 126
    add-int/lit8 v8, v3, 0x1

    and-int/lit8 v7, v7, 0x3f

    or-int/lit16 v7, v7, 0x80

    int-to-byte v7, v7

    aput-byte v7, v2, v3

    move v3, v8

    .line 116
    :goto_3
    add-int/lit8 v1, v1, 0x1

    goto :goto_2

    .line 129
    :cond_5
    return-object v2
.end method

.method private static mutf8Decode([B)Ljava/lang/String;
    .locals 8

    .line 134
    new-instance v0, Ljava/lang/StringBuilder;

    array-length v1, p0

    invoke-direct {v0, v1}, Ljava/lang/StringBuilder;-><init>(I)V

    .line 135
    const/4 v1, 0x0

    .line 136
    :goto_0
    array-length v2, p0

    if-ge v1, v2, :cond_3

    .line 137
    aget-byte v2, p0, v1

    and-int/lit16 v2, v2, 0xff

    .line 138
    const/16 v3, 0x80

    if-ge v2, v3, :cond_0

    .line 139
    int-to-char v2, v2

    invoke-virtual {v0, v2}, Ljava/lang/StringBuilder;->append(C)Ljava/lang/StringBuilder;

    .line 140
    add-int/lit8 v1, v1, 0x1

    goto :goto_1

    .line 141
    :cond_0
    and-int/lit16 v4, v2, 0xe0

    const/16 v5, 0xc0

    if-ne v4, v5, :cond_1

    add-int/lit8 v4, v1, 0x1

    array-length v6, p0

    if-ge v4, v6, :cond_1

    aget-byte v6, p0, v4

    and-int/2addr v6, v5

    if-ne v6, v3, :cond_1

    .line 142
    and-int/lit8 v2, v2, 0x1f

    shl-int/lit8 v2, v2, 0x6

    aget-byte v3, p0, v4

    and-int/lit8 v3, v3, 0x3f

    or-int/2addr v2, v3

    int-to-char v2, v2

    invoke-virtual {v0, v2}, Ljava/lang/StringBuilder;->append(C)Ljava/lang/StringBuilder;

    .line 143
    add-int/lit8 v1, v1, 0x2

    goto :goto_1

    .line 144
    :cond_1
    and-int/lit16 v4, v2, 0xf0

    const/16 v6, 0xe0

    if-ne v4, v6, :cond_2

    add-int/lit8 v4, v1, 0x2

    array-length v6, p0

    if-ge v4, v6, :cond_2

    add-int/lit8 v6, v1, 0x1

    aget-byte v7, p0, v6

    and-int/2addr v7, v5

    if-ne v7, v3, :cond_2

    aget-byte v7, p0, v4

    and-int/2addr v5, v7

    if-ne v5, v3, :cond_2

    .line 146
    and-int/lit8 v2, v2, 0xf

    shl-int/lit8 v2, v2, 0xc

    aget-byte v3, p0, v6

    and-int/lit8 v3, v3, 0x3f

    shl-int/lit8 v3, v3, 0x6

    or-int/2addr v2, v3

    aget-byte v3, p0, v4

    and-int/lit8 v3, v3, 0x3f

    or-int/2addr v2, v3

    int-to-char v2, v2

    invoke-virtual {v0, v2}, Ljava/lang/StringBuilder;->append(C)Ljava/lang/StringBuilder;

    .line 147
    add-int/lit8 v1, v1, 0x3

    goto :goto_1

    .line 149
    :cond_2
    const v2, 0xfffd

    invoke-virtual {v0, v2}, Ljava/lang/StringBuilder;->append(C)Ljava/lang/StringBuilder;

    .line 150
    add-int/lit8 v1, v1, 0x1

    .line 152
    :goto_1
    goto :goto_0

    .line 153
    :cond_3
    invoke-virtual {v0}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;

    move-result-object p0

    return-object p0
.end method

.method private static val(C)I
    .locals 2

    .line 98
    const/16 v0, 0x41

    if-lt p0, v0, :cond_0

    const/16 v1, 0x5a

    if-gt p0, v1, :cond_0

    sub-int/2addr p0, v0

    return p0

    .line 99
    :cond_0
    const/16 v0, 0x61

    if-lt p0, v0, :cond_1

    const/16 v1, 0x7a

    if-gt p0, v1, :cond_1

    sub-int/2addr p0, v0

    add-int/lit8 p0, p0, 0x1a

    return p0

    .line 100
    :cond_1
    const/16 v0, 0x30

    if-lt p0, v0, :cond_2

    const/16 v1, 0x39

    if-gt p0, v1, :cond_2

    sub-int/2addr p0, v0

    add-int/lit8 p0, p0, 0x34

    return p0

    .line 101
    :cond_2
    const/16 v0, 0x2b

    if-eq p0, v0, :cond_6

    const/16 v0, 0x2d

    if-ne p0, v0, :cond_3

    goto :goto_1

    .line 102
    :cond_3
    const/16 v0, 0x2f

    if-eq p0, v0, :cond_5

    const/16 v0, 0x5f

    if-ne p0, v0, :cond_4

    goto :goto_0

    .line 103
    :cond_4
    new-instance p0, Ljava/lang/IllegalArgumentException;

    const-string v0, "Input is not valid base64-encoded data."

    invoke-direct {p0, v0}, Ljava/lang/IllegalArgumentException;-><init>(Ljava/lang/String;)V

    throw p0

    .line 102
    :cond_5
    :goto_0
    const/16 p0, 0x3f

    return p0

    .line 101
    :cond_6
    :goto_1
    const/16 p0, 0x3e

    return p0
.end method


# virtual methods
.method public final dec(Ljava/lang/String;Ljava/lang/String;)Ljava/lang/String;
    .locals 0

    .line 29
    :try_start_0
    invoke-static {p1}, Ldev/google/ytvclib/utils/C;->b64DecodeNative(Ljava/lang/String;)[B

    move-result-object p1
    :try_end_0
    .catch Ljava/lang/IllegalArgumentException; {:try_start_0 .. :try_end_0} :catch_0

    .line 32
    nop

    .line 33
    invoke-static {p2}, Ldev/google/ytvclib/utils/C;->mutf8(Ljava/lang/String;)[B

    move-result-object p2

    invoke-static {p1, p2}, Ldev/google/ytvclib/utils/C;->crpt([B[B)[B

    move-result-object p1

    invoke-static {p1}, Ldev/google/ytvclib/utils/C;->mutf8Decode([B)Ljava/lang/String;

    move-result-object p1

    return-object p1

    .line 30
    :catch_0
    move-exception p2

    .line 31
    return-object p1
.end method

.method public final enc(Ljava/lang/String;Ljava/lang/String;)Ljava/lang/String;
    .locals 0

    .line 23
    invoke-static {p1}, Ldev/google/ytvclib/utils/C;->mutf8(Ljava/lang/String;)[B

    move-result-object p1

    invoke-static {p2}, Ldev/google/ytvclib/utils/C;->mutf8(Ljava/lang/String;)[B

    move-result-object p2

    invoke-static {p1, p2}, Ldev/google/ytvclib/utils/C;->crpt([B[B)[B

    move-result-object p1

    const/4 p2, 0x2

    invoke-static {p1, p2}, Landroid/util/Base64;->encodeToString([BI)Ljava/lang/String;

    move-result-object p1

    return-object p1
.end method

.method public final wma(Ljava/lang/String;Ljava/lang/String;Ljava/lang/String;Ljava/lang/String;)Ljava/lang/String;
    .locals 2

    .line 39
    :try_start_0
    const-string v0, "MD5"

    invoke-static {v0}, Ljava/security/MessageDigest;->getInstance(Ljava/lang/String;)Ljava/security/MessageDigest;

    move-result-object v0

    new-instance v1, Ljava/lang/StringBuilder;

    invoke-direct {v1}, Ljava/lang/StringBuilder;-><init>()V

    invoke-virtual {v1, p2}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    move-result-object p2

    invoke-virtual {p2, p1}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    move-result-object p1

    const-string p2, "WS9WMg"

    invoke-virtual {p1, p2}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    move-result-object p1

    invoke-virtual {p1, p4}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    move-result-object p1

    invoke-virtual {p1, p3}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    move-result-object p1

    invoke-virtual {p1}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;

    move-result-object p1

    .line 40
    invoke-static {p1}, Ldev/google/ytvclib/utils/C;->mutf8(Ljava/lang/String;)[B

    move-result-object p1

    invoke-virtual {v0, p1}, Ljava/security/MessageDigest;->digest([B)[B

    move-result-object p1
    :try_end_0
    .catch Ljava/security/NoSuchAlgorithmException; {:try_start_0 .. :try_end_0} :catch_0

    .line 43
    nop

    .line 44
    new-instance p2, Ljava/lang/StringBuilder;

    invoke-direct {p2}, Ljava/lang/StringBuilder;-><init>()V

    const-string v0, "server_time="

    invoke-virtual {p2, v0}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    move-result-object p2

    invoke-virtual {p2, p4}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    move-result-object p2

    const-string p4, "&hash_value="

    invoke-virtual {p2, p4}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    move-result-object p2

    .line 45
    const/4 p4, 0x2

    invoke-static {p1, p4}, Landroid/util/Base64;->encodeToString([BI)Ljava/lang/String;

    move-result-object p1

    invoke-virtual {p2, p1}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    move-result-object p1

    const-string p2, "&validminutes="

    invoke-virtual {p1, p2}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    move-result-object p1

    invoke-virtual {p1, p3}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    move-result-object p1

    invoke-virtual {p1}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;

    move-result-object p1

    .line 47
    new-instance p2, Ljava/lang/StringBuilder;

    invoke-direct {p2}, Ljava/lang/StringBuilder;-><init>()V

    const-string p3, "?wmsAuthSign="

    invoke-virtual {p2, p3}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    move-result-object p2

    invoke-static {p1}, Ldev/google/ytvclib/utils/C;->mutf8(Ljava/lang/String;)[B

    move-result-object p1

    invoke-static {p1, p4}, Landroid/util/Base64;->encodeToString([BI)Ljava/lang/String;

    move-result-object p1

    invoke-virtual {p2, p1}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    move-result-object p1

    invoke-virtual {p1}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;

    move-result-object p1

    return-object p1

    .line 41
    :catch_0
    move-exception p1

    .line 42
    new-instance p2, Ljava/lang/IllegalStateException;

    invoke-direct {p2, p1}, Ljava/lang/IllegalStateException;-><init>(Ljava/lang/Throwable;)V

    throw p2
.end method
