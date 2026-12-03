import Navbar from "@/components/Navbar";
import Footer from "@/components/Footer";
import { Link } from "react-router-dom";

const PrivacyPolicy = () => (
  <div className="min-h-screen bg-background flex flex-col">
    <Navbar />
    <main className="container mx-auto flex-1 max-w-4xl px-4 py-16">
      <div className="mb-10 text-center">
        <p className="mb-2 text-xs font-bold uppercase tracking-[0.25em] text-primary">Praisomart</p>
        <h1 className="font-display text-4xl font-bold">Privacy Policy</h1>
        <p className="mx-auto mt-3 max-w-2xl text-sm text-muted-foreground">This notice explains how information is used when you visit Praisomart or place an order.</p>
      </div>
      <article className="space-y-8 rounded-3xl border bg-card p-6 leading-7 sm:p-10">
        <section><h2 className="mb-2 text-xl font-semibold">1. Information we collect</h2><p className="text-sm text-muted-foreground">We may collect information you provide when registering, ordering or contacting support, such as your name, email address, phone number, delivery address, order details and support messages. Basic technical information may be processed to operate and protect the website.</p></section>
        <section><h2 className="mb-2 text-xl font-semibold">2. How we use information</h2><p className="text-sm text-muted-foreground">We use information to manage accounts, process orders, arrange delivery, provide order updates, respond to enquiries, prevent misuse and improve the shopping experience.</p></section>
        <section><h2 className="mb-2 text-xl font-semibold">3. Payments</h2><p className="text-sm text-muted-foreground">Online payments are processed by the payment provider displayed at checkout. Praisomart does not ask customers to disclose UPI PINs, card PINs, passwords or one-time passwords to support staff. Enter payment details only in the provider's secure checkout.</p></section>
        <section><h2 className="mb-2 text-xl font-semibold">4. Service providers</h2><p className="text-sm text-muted-foreground">Information needed to complete a transaction may be shared with relevant service providers, such as payment processors, delivery partners, website hosting providers and email providers. These providers process information to perform their services.</p></section>
        <section><h2 className="mb-2 text-xl font-semibold">5. Security and retention</h2><p className="text-sm text-muted-foreground">Reasonable technical and organisational measures are used to protect account and order information. Records may be retained as required to provide the service, resolve disputes and comply with applicable record-keeping obligations.</p></section>
        <section><h2 className="mb-2 text-xl font-semibold">6. Your choices</h2><p className="text-sm text-muted-foreground">You may contact us to request access to or correction of information associated with your account. We may need to verify your identity before acting on a request.</p></section>
        <section><h2 className="mb-2 text-xl font-semibold">7. Contact</h2><p className="text-sm text-muted-foreground">For privacy questions, email <a className="font-semibold text-primary underline" href="mailto:praisomart@gmail.com">praisomart@gmail.com</a> or call <a className="font-semibold text-primary underline" href="tel:+919566987450">+919566987450</a>.</p></section>
        <p className="border-t pt-5 text-xs text-muted-foreground">Praisomart should review this notice against its actual data flows, processors, retention practices and applicable legal requirements before treating it as its final legal policy.</p>
      </article>
      <div className="mt-8 text-center"><Link to="/" className="font-semibold text-primary hover:underline">Back to shopping</Link></div>
    </main>
    <Footer />
  </div>
);

export default PrivacyPolicy;
