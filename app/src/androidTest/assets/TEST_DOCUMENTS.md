# TeX Files for PDF Testing

The LaTeX files are used to generate test PDFs.

---

## 1. `test-simple.tex`

```tex
\documentclass{article}
\usepackage[pdftitle={Test Document}, pdfauthor={Test Author}]{hyperref}
\pagestyle{empty}
\begin{document}
	Test Text
\end{document}
```

---

## 2. `test-multipage.tex`

```tex
\documentclass{article}
\usepackage[pdftitle={Multi Page Document}, pdfauthor={Test Author}]{hyperref}
\pagestyle{empty}
\begin{document}
	
	\section{Chapter One}
	Page One Content
	\newpage
	
	\section{Chapter Two}
	Page Two Content
	\newpage
	
	\section{Chapter Three}
	Page Three Content
	\newpage
	
	\section{Chapter Four}
	Page Four Content
\end{document}
```

---

## 3. `test-encrypted.tex`

```tex
\documentclass{article}
\usepackage[pdftitle={Encrypted Document}, pdfauthor={Test Author}]{hyperref}
\pagestyle{empty}
\begin{document}
	Password-Protected Content
\end{document}
```

**Encrypt:**
```bash
qpdf --encrypt testpass testpass 256 -- test-encrypted.pdf test-encrypted.pdf
```

`test-marked-text.pdf` is a 400 × 600 pt page with two 20 pt Helvetica lines. Both begin with “Needle”, at (96, 390) and (182, 140) in PDF coordinates. The first is inside nested marked-content groups and the second inside a single group. The search test checks the highlights against these printed positions.
