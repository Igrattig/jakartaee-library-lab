<?xml version="1.0" encoding="UTF-8"?>
<xsl:stylesheet version="1.0" xmlns:xsl="http://www.w3.org/1999/XSL/Transform">
    <xsl:output method="html" encoding="UTF-8"/>
    <xsl:template match="/">
        <html lang="ru">
            <head>
                <meta name="viewport" content="width=device-width, initial-scale=1"/>
                <title>Библиотека · REST API</title>
                <link rel="stylesheet" href="/style.css"/>
            </head>
            <body>
                <header class="topbar">
                    <div class="wrap">
                        <a class="logo" href="/">Библиотека</a>
                        <nav>
                            <a href="/api/authors?format=xml">Авторы</a>
                            <a href="/api/books?format=xml">Книги</a>
                        </nav>
                    </div>
                </header>
                <main class="wrap"><xsl:apply-templates select="*"/></main>
                <footer class="wrap footer">Практическая работа №3 · XML и XSLT</footer>
            </body>
        </html>
    </xsl:template>

    <xsl:template match="authors|author">
        <h1><xsl:choose><xsl:when test="self::author">Автор</xsl:when>
            <xsl:otherwise>Авторы</xsl:otherwise></xsl:choose></h1>
        <div class="table-wrap">
            <table class="table">
                <thead><tr><th>ID</th><th>ФИО</th><th>Страна</th><th>Год рождения</th><th>Книги</th></tr></thead>
                <tbody>
                    <xsl:for-each select="self::author | author">
                        <tr>
                            <td><xsl:value-of select="id"/></td>
                            <td><a href="/api/authors/{id}?format=xml"><xsl:value-of select="fullName"/></a></td>
                            <td><xsl:value-of select="country"/></td>
                            <td><xsl:value-of select="birthYear"/></td>
                            <td><a href="/api/authors/{id}/books?format=xml">Книги автора</a></td>
                        </tr>
                    </xsl:for-each>
                </tbody>
            </table>
        </div>
        <xsl:if test="self::authors and not(author)"><p>В каталоге пока нет авторов.</p></xsl:if>
    </xsl:template>

    <xsl:template match="books|book">
        <h1><xsl:choose><xsl:when test="self::book">Книга</xsl:when>
            <xsl:otherwise>Книги</xsl:otherwise></xsl:choose></h1>
        <div class="table-wrap">
            <table class="table">
                <thead><tr><th>ID</th><th>Название</th><th>Жанр</th><th>Год</th><th>Страниц</th><th>Автор</th></tr></thead>
                <tbody>
                    <xsl:for-each select="self::book | book">
                        <tr>
                            <td><xsl:value-of select="id"/></td>
                            <td><a href="/api/books/{id}?format=xml"><xsl:value-of select="title"/></a></td>
                            <td><xsl:value-of select="genre"/></td>
                            <td><xsl:value-of select="publishYear"/></td>
                            <td><xsl:value-of select="pages"/></td>
                            <td><a href="/api/authors/{authorId}?format=xml">Автор №<xsl:value-of select="authorId"/></a></td>
                        </tr>
                    </xsl:for-each>
                </tbody>
            </table>
        </div>
        <xsl:if test="self::books and not(book)"><p>Книг пока нет.</p></xsl:if>
    </xsl:template>

    <xsl:template match="Map">
        <h1>Ошибка <xsl:value-of select="status"/></h1>
        <p class="msg msg-error"><xsl:value-of select="error"/></p>
    </xsl:template>

    <xsl:template match="error">
        <h1>Ошибка</h1>
        <p class="msg msg-error"><xsl:value-of select="message"/></p>
    </xsl:template>
</xsl:stylesheet>
