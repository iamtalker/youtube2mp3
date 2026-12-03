package com.example.share2mp3

// [앱마다 맞출 곳] 이 모듈은 문자열을 tr()/trf() 로 감싼다. 앱에 번역 함수가 있으면 이 파일을 지우고 앱의 함수를 쓰라.
// 번역이 없으면 아래 기본 구현을 그대로 쓴다(한국어 문장이 그대로 나온다).
fun tr(s: String): String = s
fun trf(s: String, vararg args: Any?): String = String.format(s, *args)
