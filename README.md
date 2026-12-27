# Mini Object Mapper

کتابخانهٔ کوچک Java 25 برای تبدیل دوطرفهٔ اشیای جاوا و `Map<String, Object>` است. در زمان اجرا فقط به JDK وابسته است. JUnit فقط در تست‌ها استفاده می‌شود.

## ساخت و اجرا

پیش‌نیازها JDK 25 و Maven 3.9.x هستند. برای اولین ساخت، دسترسی به Maven Central یا مخزن جایگزین لازم است. در ریشهٔ پروژه اجرا کنید و مطمئن شوید خروجی دستور اول Java 25 را نشان می‌دهد.

```bash
mvn -version
mvn clean verify
java -cp "mapper/target/classes:demo/target/classes" dev.mini.demo.Demo
```

در ویندوز بین مسیرهای classpath از `;` استفاده کنید.

در Demo، یک سبد معاملات ارزی از Map ساخته می‌شود. کلید مشتری به عدد تبدیل می‌شود، برچسب‌های تکراری حذف می‌شوند و تاریخ با الگوی هشت‌رقمی خوانده می‌شود. بعد از تغییر وضعیت معامله، برنامه خروجی را دوباره می‌خواند و در صورت موفقیت `Round trip OK` چاپ می‌کند.

## نمونهٔ استفاده

```java
import dev.mini.mapper.*;
import java.util.Map;

class Customer {
    @MapName("customer_id") private long id;
    @MapIgnore private String privateNote;
    private String name;
}

class Example {
    public static void main(String[] args) {
        var mapper = new MiniObjectMapper();
        var customer = mapper.fromMap(Map.of("customer_id", "119", "name", "Sara"), Customer.class);
        System.out.println(mapper.toMap(customer)); // {customer_id=119, name=Sara}
    }
}
```

## استفاده در یک پروژهٔ دیگر

با اجرای `mvn -pl mapper -am install` کتابخانه در مخزن محلی Maven نصب می‌شود. وابستگی زیر را به پروژهٔ مقصد اضافه کنید.

```xml
<dependency>
  <groupId>dev.mini</groupId>
  <artifactId>mini-object-mapper</artifactId>
  <version>1.0.0</version>
</dependency>
```

## راهنمای پروژه

- [سورس کتابخانه](mapper/src/main/java/dev/mini/mapper) شامل API، تبدیل مقادیر، پیمایش بازگشتی و کش اطلاعات کلاس‌هاست.
- [نمونهٔ اجرایی](demo/src/main/java/dev/mini/demo/Demo.java) نحوهٔ ثبت Converter و پردازش مجموعه‌های تو‌در‌تو را نشان می‌دهد.
- [تست‌ها](mapper/src/test/java/dev/mini/mapper/MiniObjectMapperTest.java) رفتارهای عادی و خطاها را پوشش می‌دهند.
- [قرارداد API](docs/API.md) انواع مجاز، رفتار null، خطاها و محدودیت‌ها را توضیح می‌دهد.
- [معماری و تصمیم‌های طراحی](docs/ARCHITECTURE.md) مسئولیت کلاس‌ها و هزینهٔ انتخاب‌ها را توضیح می‌دهد.

پس از انتقال سورس به GitHub، گردش کار [build.yml](.github/workflows/build.yml) برای push و pull request ساخت، تست و Demo را اجرا می‌کند.
