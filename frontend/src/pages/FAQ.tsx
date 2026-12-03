import Navbar from "@/components/Navbar";
import Footer from "@/components/Footer";
import { Link } from "react-router-dom";
import { Mail, MessageCircle } from "lucide-react";

const supportMessage = encodeURIComponent("Hello Praisomart, I need help with my order.");

const faqs = [
  { question: "How do I find a product?", answer: "Open Shop All to browse the catalogue. Use the search field to find products by name or colour. Each product has its own product ID shown in the product details." },
  { question: "How do product colours and sizes work?", answer: "Open a product and select one of the colours and available size or type variants shown. Price and stock depend on the selected variant. Only options displayed on that product are available." },
  { question: "How do I place an order?", answer: "Add the required product variant to your cart, choose a saved or new delivery address, select an available payment method and complete checkout." },
  { question: "Which payment methods are available?", answer: "Online payments are presented through Razorpay. The methods shown at checkout depend on the merchant account and payment methods enabled by Razorpay. Cash on Delivery is available only where shown." },
  { question: "How do I check my order status?", answer: "Sign in, open your Profile and go to Order History. Contact support with your order number if you need help." },
  { question: "What is the damage return policy?", answer: "A return request is accepted only for an item that arrives damaged. Report the damage within 7 calendar days of delivery and share your order number and clear photographs of the item and packaging. Change-of-mind returns are not accepted." },
  { question: "How do I contact support?", answer: "Email praisomart@gmail.com or message +91 95669 87450 on WhatsApp. WhatsApp opens a direct support conversation; email opens your email application." }
];

const FAQ = () => (
  <div className="min-h-screen bg-background flex flex-col">
    <Navbar />
    <main className="container mx-auto flex-1 max-w-4xl px-4 py-16">
      <div className="mb-10 text-center">
        <p className="mb-2 text-xs font-bold uppercase tracking-[0.25em] text-primary">Praisomart Customer Care</p>
        <h1 className="font-display text-4xl font-bold">Frequently Asked Questions</h1>
        <p className="mx-auto mt-3 max-w-2xl text-sm text-muted-foreground">Answers about products, orders, payments and customer support.</p>
      </div>
      <div className="space-y-4">
        {faqs.map((faq) => (
          <details key={faq.question} className="group rounded-2xl border bg-card p-5 open:border-primary/30">
            <summary className="cursor-pointer list-none pr-6 font-semibold">{faq.question}</summary>
            <p className="mt-3 text-sm leading-7 text-muted-foreground">{faq.answer}</p>
          </details>
        ))}
      </div>
      <div className="mt-10 flex flex-col justify-center gap-3 sm:flex-row">
        <a href={`https://wa.me/919566987450?text=${supportMessage}`} target="_blank" rel="noreferrer" className="inline-flex items-center justify-center gap-2 rounded-xl bg-primary px-6 py-3 font-semibold text-primary-foreground">
          <MessageCircle size={17}/> WhatsApp Support
        </a>
        <a href={`mailto:${SUPPORT_EMAIL}`} className="inline-flex items-center justify-center gap-2 rounded-xl border px-6 py-3 font-semibold">
          <Mail size={17}/> Email Support
        </a>
        <Link to="/return-policy" className="inline-flex items-center justify-center rounded-xl border px-6 py-3 font-semibold">Damage Return Policy</Link>
      </div>
    </main>
    <Footer />
  </div>
);

export default FAQ;
